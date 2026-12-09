#!/usr/bin/env python3
"""BioFab Linux Server Monitoring Agent.

Collects CPU, memory, disk, network, load and uptime for the host and posts
them to the BioFab backend /api/v1/infrastructure/ingest endpoint (authenticated
with the shared agent key). Uses psutil when available and falls back to /proc.
"""
from __future__ import annotations

import json
import os
import platform
import socket
import time
import urllib.error
import urllib.request
from pathlib import Path

try:
    import psutil  # type: ignore
    HAS_PSUTIL = True
except Exception:  # pragma: no cover
    HAS_PSUTIL = False


BACKEND_URL = os.getenv("BIOFAB_BACKEND_URL", "http://localhost:8080").rstrip("/")
AGENT_KEY = os.getenv("MONITOR_AGENT_KEY", "change-me-agent-key")
INTERVAL = float(os.getenv("MONITOR_INTERVAL", "15"))
NODE_ID = os.getenv("NODE_ID", socket.gethostname())
AGENT_VERSION = "1.0.0"


def read_proc(path: str) -> str:
    try:
        return Path(path).read_text(encoding="utf-8")
    except Exception:
        return ""


def collect() -> dict:
    data = {
        "nodeId": NODE_ID,
        "hostname": socket.gethostname(),
        "osName": platform.platform(),
        "kernelVersion": platform.release(),
        "agentVersion": AGENT_VERSION,
        "recordedAt": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
    }
    if HAS_PSUTIL:
        vm = psutil.virtual_memory()
        disk = psutil.disk_usage("/")
        net = psutil.net_io_counters()
        try:
            load1, load5, _ = os.getloadavg()
        except OSError:
            load1 = load5 = 0.0
        data.update({
            "cpuPercent": psutil.cpu_percent(interval=1),
            "memoryPercent": vm.percent,
            "diskPercent": disk.percent,
            "loadAvg1": round(load1, 2),
            "loadAvg5": round(load5, 2),
            "uptimeSeconds": time.time() - psutil.boot_time(),
            "processCount": len(psutil.pids()),
            "networkRxBytes": float(net.bytes_recv),
            "networkTxBytes": float(net.bytes_sent),
        })
    else:
        data.update(_collect_proc())
    return data


def _collect_proc() -> dict:
    out = {}
    try:
        meminfo = read_proc("/proc/meminfo")
        total = free = avail = 0
        for line in meminfo.splitlines():
            if line.startswith("MemTotal:"):
                total = int(line.split()[1])
            elif line.startswith("MemAvailable:"):
                avail = int(line.split()[1])
        if total:
            used = total - avail
            out["memoryPercent"] = round(used / total * 100, 2)
    except Exception:
        out["memoryPercent"] = 0.0
    try:
        load = read_proc("/proc/loadavg").split()
        out["loadAvg1"] = float(load[0])
        out["loadAvg5"] = float(load[1])
    except Exception:
        out["loadAvg1"] = out["loadAvg5"] = 0.0
    try:
        stat = read_proc("/proc/stat").splitlines()[0].split()
        total = sum(int(x) for x in stat[1:])
        idle = int(stat[4])
        # CPU percent approximated across process lifetime (single snapshot).
        out["cpuPercent"] = round((1 - idle / total) * 100, 2) if total else 0.0
    except Exception:
        out["cpuPercent"] = 0.0
    try:
        st = os.statvfs("/")
        used = (st.f_blocks - st.f_bfree) * st.f_frsize
        total = st.f_blocks * st.f_frsize
        out["diskPercent"] = round(used / total * 100, 2) if total else 0.0
    except Exception:
        out["diskPercent"] = 0.0
    return out


def post(data: dict) -> bool:
    body = json.dumps(data).encode("utf-8")
    req = urllib.request.Request(
        f"{BACKEND_URL}/api/v1/infrastructure/ingest",
        data=body,
        headers={"Content-Type": "application/json", "X-Agent-Key": AGENT_KEY},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return 200 <= resp.status < 300
    except (urllib.error.URLError, urllib.error.HTTPError) as exc:
        print(f"[monitor] ingest failed: {exc}")
        return False


def main() -> None:
    print(f"BioFab monitor agent starting for node={NODE_ID} -> {BACKEND_URL}")
    while True:
        try:
            data = collect()
            ok = post(data)
            print(f"[monitor] cpu={data.get('cpuPercent')}% mem={data.get('memoryPercent')}% "
                  f"disk={data.get('diskPercent')}% sent={ok}")
        except Exception as exc:  # noqa: BLE001
            print(f"[monitor] error: {exc}")
        time.sleep(INTERVAL)


if __name__ == "__main__":
    main()
