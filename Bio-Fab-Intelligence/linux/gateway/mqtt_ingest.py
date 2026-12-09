#!/usr/bin/env python3
"""BioFab Linux Edge Gateway.

Bridges bioreactor sensor telemetry (MQTT) into the BioFab backend telemetry API.

Features
--------
* Authenticates to the backend and refreshes the JWT automatically.
* Subscribes to MQTT topics for bioreactor telemetry.
* Validates and normalises readings.
* Buffers readings to a local JSONL spool when the backend is unreachable and
  replays them once connectivity is restored (offline-first).
* Can run in SIMULATION mode to emit synthetic telemetry when no real
  equipment/MQTT broker is available.

Telemetry is SIMULATED unless a real broker/equipment is configured. The script
never claims real equipment integration.
"""
from __future__ import annotations

import json
import os
import random
import signal
import sys
import time
from dataclasses import dataclass, field
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Dict, List, Optional

try:
    import requests
except ImportError:  # pragma: no cover
    print("ERROR: 'requests' is required (pip install -r requirements.txt)")
    raise

try:
    import paho.mqtt.client as mqtt  # type: ignore
    HAS_MQTT = True
except Exception:  # pragma: no cover
    HAS_MQTT = False


def env(name: str, default: str) -> str:
    return os.getenv(name, default)


BACKEND_URL = env("BIOFAB_BACKEND_URL", "http://localhost:8080").rstrip("/")
USERNAME = env("BIOFAB_USERNAME", "operator")
PASSWORD = env("BIOFAB_PASSWORD", "Operator@12345")

MQTT_BROKER = env("MQTT_BROKER", "localhost")
MQTT_PORT = int(env("MQTT_PORT", "1883"))
MQTT_TOPIC = env("MQTT_TOPIC", "biofab/bioreactor/+/telemetry")
SIMULATE = env("SIMULATE", "0") == "1"
SIM_INTERVAL = float(env("SIM_INTERVAL", "5"))
SPOOL_PATH = Path(env("SPOOL_PATH", "/var/lib/biofab/gateway_spool.jsonl"))

PARAMETER_TYPES = ["TEMPERATURE", "PH", "DISSOLVED_OXYGEN", "AGITATION_SPEED", "PRESSURE"]
VALID_RANGES = {
    "TEMPERATURE": (-10.0, 80.0),
    "PH": (0.0, 14.0),
    "DISSOLVED_OXYGEN": (0.0, 120.0),
    "AGITATION_SPEED": (0.0, 1000.0),
    "PRESSURE": (0.0, 10.0),
}

_running = True


def _stop(signum, frame):  # noqa: ANN001
    global _running
    _running = False
    print("Shutdown requested, finishing current cycle...")


signal.signal(signal.SIGINT, _stop)
signal.signal(signal.SIGTERM, _stop)


@dataclass
class Auth:
    token: Optional[str] = None
    expires_at: float = 0.0
    session: Any = field(default_factory=requests.Session)

    def ensure(self) -> str:
        if self.token and time.time() < self.expires_at - 30:
            return self.token
        resp = self.session.post(
            f"{BACKEND_URL}/api/v1/auth/login",
            json={"username": USERNAME, "password": PASSWORD},
            timeout=15,
        )
        resp.raise_for_status()
        data = resp.json()["data"]
        self.token = data["accessToken"]
        self.expires_at = time.time() + int(data.get("expiresIn", 3600))
        return self.token

    def headers(self) -> Dict[str, str]:
        return {"Authorization": f"Bearer {self.ensure()}", "Content-Type": "application/json"}


AUTH = Auth()


def validate_point(point: Dict[str, Any]) -> Optional[Dict[str, Any]]:
    ptype = str(point.get("parameterType") or point.get("parameter") or "").upper()
    if ptype not in PARAMETER_TYPES:
        return None
    try:
        value = float(point.get("value"))
    except (TypeError, ValueError):
        return None
    lo, hi = VALID_RANGES[ptype]
    if not (lo <= value <= hi):
        print(f"Discarding out-of-range {ptype}={value}")
        return None
    return {
        "parameterType": ptype,
        "value": value,
        "unit": point.get("unit"),
        "sensorTag": point.get("sensorTag"),
        "recordedAt": point.get("recordedAt") or datetime.now(timezone.utc).isoformat(),
    }


def post_batch(bioreactor_id: int, points: List[Dict[str, Any]], run_id: Optional[int] = None) -> bool:
    payload = {"bioreactorId": bioreactor_id, "points": points}
    if run_id is not None:
        payload["fermentationRunId"] = run_id
    try:
        resp = AUTH.session.post(
            f"{BACKEND_URL}/api/v1/process-parameters/readings/batch",
            json=payload, headers=AUTH.headers(), timeout=15,
        )
        if resp.status_code == 401:
            AUTH.token = None
            resp = AUTH.session.post(
                f"{BACKEND_URL}/api/v1/process-parameters/readings/batch",
                json=payload, headers=AUTH.headers(), timeout=15,
            )
        resp.raise_for_status()
        return True
    except Exception as exc:  # noqa: BLE001
        print(f"Backend unavailable ({exc}); buffering {len(points)} points")
        buffer(bioreactor_id, run_id, points)
        return False


def buffer(bioreactor_id: int, run_id: Optional[int], points: List[Dict[str, Any]]) -> None:
    SPOOL_PATH.parent.mkdir(parents=True, exist_ok=True)
    with SPOOL_PATH.open("a", encoding="utf-8") as fh:
        fh.write(json.dumps({"bioreactorId": bioreactor_id, "fermentationRunId": run_id,
                             "points": points, "bufferedAt": datetime.now(timezone.utc).isoformat()}) + "\n")


def flush_spool() -> None:
    if not SPOOL_PATH.exists():
        return
    lines = SPOOL_PATH.read_text(encoding="utf-8").splitlines()
    if not lines:
        return
    remaining: List[str] = []
    for line in lines:
        try:
            rec = json.loads(line)
        except json.JSONDecodeError:
            continue
        if not post_batch(rec["bioreactorId"], rec["points"], rec.get("fermentationRunId")):
            remaining.append(line)
    SPOOL_PATH.write_text("\n".join(remaining) + ("\n" if remaining else ""), encoding="utf-8")
    print(f"Spool flush complete; {len(remaining)} records still buffered")


def on_message(client, userdata, msg):  # noqa: ANN001
    try:
        payload = json.loads(msg.payload.decode("utf-8"))
    except Exception:  # noqa: BLE001
        print(f"Invalid JSON on {msg.topic}")
        return
    bioreactor_id = payload.get("bioreactorId")
    if bioreactor_id is None:
        return
    points = payload.get("points") or [payload]
    clean = [validate_point(p) for p in points]
    clean = [p for p in clean if p]
    if clean:
        post_batch(int(bioreactor_id), clean, payload.get("fermentationRunId"))


def run_mqtt() -> None:
    if not HAS_MQTT:
        print("paho-mqtt not installed; falling back to simulation mode")
        run_simulation()
        return
    client = mqtt.Client()
    client.on_message = on_message
    client.connect(MQTT_BROKER, MQTT_PORT, keepalive=60)
    client.subscribe(MQTT_TOPIC)
    print(f"Subscribed to {MQTT_TOPIC} on {MQTT_BROKER}:{MQTT_PORT}")
    client.loop_start()
    last_flush = 0.0
    while _running:
        if time.time() - last_flush > 60:
            flush_spool()
            last_flush = time.time()
        time.sleep(1)
    client.loop_stop()
    client.disconnect()


def run_simulation() -> None:
    print("Running in SIMULATION mode (synthetic telemetry, NOT real equipment)")
    targets = {
        "TEMPERATURE": 37.0, "PH": 7.0, "DISSOLVED_OXYGEN": 40.0,
        "AGITATION_SPEED": 250.0, "PRESSURE": 1.2,
    }
    bioreactor_id = int(env("SIM_BIOREACTOR_ID", "1"))
    run_id_env = os.getenv("SIM_FERMENTATION_RUN_ID")
    run_id = int(run_id_env) if run_id_env else None
    while _running:
        points = []
        for ptype, target in targets.items():
            value = target + random.uniform(-0.03, 0.03) * target
            points.append(validate_point({"parameterType": ptype, "value": round(value, 3)}))
        post_batch(bioreactor_id, [p for p in points if p], run_id)
        flush_spool()
        time.sleep(SIM_INTERVAL)


def main() -> int:
    print("BioFab Edge Gateway starting...")
    try:
        AUTH.ensure()
    except Exception as exc:  # noqa: BLE001
        print(f"WARNING: initial authentication failed: {exc}")
    if SIMULATE or not HAS_MQTT:
        run_simulation()
    else:
        run_mqtt()
    return 0


if __name__ == "__main__":
    sys.exit(main())
