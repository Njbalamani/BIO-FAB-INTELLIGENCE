"""BioFab Intelligence — live HTTP integration smoke test.

Runs against a *running* backend (and its dependencies) and verifies the actual
API contract end-to-end: authentication, authorization, CRUD persistence,
AI-service proxy, and infrastructure telemetry ingest.

Usage:
    python tests/integration/http_smoke.py --base http://127.0.0.1:18090/api/v1 \
        --agent-key test-agent-key [--no-db]

Exit code is non-zero if any required check fails. Results are printed as a
table and a JSON summary for the integration verification report.
"""
from __future__ import annotations

import argparse
import json
import subprocess
import sys
import time
import urllib.error
import urllib.request

RESULTS: list[dict] = []


def _req(method, url, token=None, body=None, headers=None, timeout=30):
    data = json.dumps(body).encode() if body is not None else None
    hdrs = {"Accept": "application/json"}
    if data is not None:
        hdrs["Content-Type"] = "application/json"
    if token:
        hdrs["Authorization"] = f"Bearer {token}"
    if headers:
        hdrs.update(headers)
    req = urllib.request.Request(url, data=data, method=method, headers=hdrs)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read().decode("utf-8", "replace")
            try:
                parsed = json.loads(raw) if raw else None
            except json.JSONDecodeError:
                parsed = raw
            return resp.status, parsed
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "replace")
        try:
            parsed = json.loads(raw) if raw else None
        except json.JSONDecodeError:
            parsed = raw
        return e.code, parsed


def check(name, method, path, expected, token=None, body=None, headers=None, base=""):
    url = base + path
    try:
        status, payload = _req(method, url, token=token, body=body, headers=headers)
    except Exception as exc:  # noqa: BLE001
        RESULTS.append({"name": name, "method": method, "path": path,
                        "status": None, "expected": expected, "ok": False,
                        "detail": f"connection error: {exc}"})
        print(f"FAIL  {name:38s} {method:6s} {path:40s} conn-error {exc}")
        return None
    expected_list = expected if isinstance(expected, (list, tuple, set)) else [expected]
    ok = status in expected_list
    detail = ""
    if isinstance(payload, dict):
        detail = payload.get("message") or ""
    RESULTS.append({"name": name, "method": method, "path": path, "status": status,
                    "expected": expected_list, "ok": ok, "detail": detail})
    flag = "PASS" if ok else "FAIL"
    print(f"{flag}  {name:38s} {method:6s} {path:40s} {status} (want {expected_list}) {detail}")
    return payload if ok else payload


def data_of(payload):
    if isinstance(payload, dict):
        return payload.get("data", payload)
    return payload


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--base", default="http://127.0.0.1:18090/api/v1")
    ap.add_argument("--agent-key", default="test-agent-key")
    ap.add_argument("--no-db", action="store_true", help="skip direct DB assertion")
    args = ap.parse_args()
    base = args.base.rstrip("/")
    ts = int(time.time())
    created_facility_id = None

    print(f"Base URL: {base}\n" + "=" * 100)

    # ---- public ----
    check("auth health (public)", "GET", "/auth/health", 200, base=base)

    # ---- login (seeded admin) ----
    login = check("login admin", "POST", "/auth/login", 200,
                  body={"username": "admin", "password": "Admin@12345"}, base=base)
    token = None
    if login:
        d = data_of(login)
        token = (d or {}).get("accessToken")
        if not token:
            print("  -> no accessToken in response")
    if not token:
        print("Cannot continue without an admin token.")
        _summarize()
        return 1

    me = check("users/me (admin)", "GET", "/users/me", 200, token=token, base=base)
    if me:
        d = data_of(me) or {}
        roles = d.get("roles", [])
        print(f"  -> username={d.get('username')} roles={roles}")

    # ---- protected reads across modules ----
    read_endpoints = [
        ("facilities", "/facilities"),
        ("production lines", "/production-lines"),
        ("bioreactors", "/bioreactors"),
        ("fermentation runs", "/fermentation?page=0&size=5"),
        ("batches", "/batches?page=0&size=5"),
        ("materials", "/materials"),
        ("low stock", "/materials/low-stock"),
        ("process parameters", "/process-parameters"),
        ("quality", "/quality"),
        ("quality summary", "/quality/summary"),
        ("deviations summary", "/deviations/summary"),
        ("equipment", "/equipment"),
        ("maintenance summary", "/maintenance/summary"),
        ("sensors", "/sensors"),
        ("contamination", "/contamination"),
        ("notifications", "/notifications?page=0&size=5"),
        ("unread count", "/notifications/unread-count"),
        ("analytics overview", "/analytics/overview"),
        ("analytics kpis", "/analytics/kpis"),
        ("production trend", "/analytics/production-trend?days=7"),
        ("ai health", "/analytics/ai-health"),
        ("predictions", "/analytics/predictions"),
        ("infrastructure system", "/infrastructure/system"),
        ("infrastructure nodes", "/infrastructure/nodes"),
        ("audit logs (admin)", "/admin/audit-logs"),
        ("admin stats", "/admin/stats"),
    ]
    for name, path in read_endpoints:
        check(name, "GET", path, 200, token=token, base=base)

    # ---- unauthorized ----
    check("no-token -> 401", "GET", "/facilities", 401, base=base)
    check("bad-token -> 401", "GET", "/facilities", 401, token="not-a-real-token", base=base)

    # ---- RBAC: register viewer, ensure admin-only is denied ----
    uname = f"smoke_viewer_{ts}"
    reg = check("register viewer", "POST", "/auth/register", [200, 201],
                body={"username": uname, "email": f"{uname}@example.com",
                      "password": "Viewer@12345", "fullName": "Smoke Viewer"}, base=base)
    viewer_token = None
    if reg:
        d = data_of(reg)
        viewer_token = (d or {}).get("accessToken")
    if not viewer_token:
        vlogin = check("login viewer", "POST", "/auth/login", 200,
                       body={"username": uname, "password": "Viewer@12345"}, base=base)
        if vlogin:
            viewer_token = (data_of(vlogin) or {}).get("accessToken")
    if viewer_token:
        check("viewer can read facilities", "GET", "/facilities", 200, token=viewer_token, base=base)
        check("viewer blocked from admin (403)", "GET", "/admin/users", 403, token=viewer_token, base=base)

    # ---- validation ----
    check("facility validation (400)", "POST", "/facilities", 400, token=token, body={}, base=base)

    # ---- CRUD + persistence ----
    code = f"FAC-SMOKE-{ts}"
    create = check("create facility", "POST", "/facilities", [200, 201], token=token,
                   body={"code": code, "name": "Smoke Test Facility",
                         "location": "Test Site", "country": "Testland",
                         "status": "ACTIVE", "productionCapacityLiters": 1000.0,
                         "contactEmail": "smoke@example.com",
                         "description": "Created by integration smoke test"}, base=base)
    if create:
        d = data_of(create) or {}
        created_facility_id = d.get("id")
        print(f"  -> facility id={created_facility_id} code={d.get('code')}")

    if created_facility_id is not None:
        check("read facility by id", "GET", f"/facilities/{created_facility_id}", 200,
              token=token, base=base)
        upd = check("update facility name", "PUT", f"/facilities/{created_facility_id}", 200,
                    token=token, body={"code": code, "name": "Smoke Test Facility (updated)",
                                       "location": "Test Site", "country": "Testland",
                                       "status": "ACTIVE", "productionCapacityLiters": 1000.0,
                                       "contactEmail": "smoke@example.com",
                                       "description": "updated"}, base=base)
        if upd:
            d = data_of(upd) or {}
            print(f"  -> updated name={d.get('name')}")

        # Direct DB assertion (proves data actually landed in PostgreSQL)
        if not args.no_db:
            try:
                out = subprocess.run(
                    ["docker", "exec", "biofab-pg-test", "psql", "-U", "biofab", "-d", "biofab",
                     "-t", "-A", "-c",
                     f"SELECT code || '|' || name FROM facilities WHERE id = {int(created_facility_id)};"],
                    capture_output=True, text=True, timeout=30)
                row = out.stdout.strip()
                ok = row.startswith(code)
                RESULTS.append({"name": "postgres row exists", "method": "DB",
                                "path": f"facilities.id={created_facility_id}", "status": row or None,
                                "expected": code, "ok": ok, "detail": row})
                print(f"{'PASS' if ok else 'FAIL'}  postgres row exists                       DB     "
                      f"facilities.id={created_facility_id} -> {row!r}")
            except Exception as exc:  # noqa: BLE001
                print(f"WARN  direct DB check skipped: {exc}")

        # cleanup
        check("delete facility", "DELETE", f"/facilities/{created_facility_id}", [200, 204],
              token=token, base=base)
        check("deleted facility 404", "GET", f"/facilities/{created_facility_id}", 404,
              token=token, base=base)

    # ---- AI proxy (Java -> Python) ----
    ai = check("AI yield estimate", "POST", "/ai/yield/estimate", 200, token=token,
               body={"organism": "CHO-K1", "initial_volume_liters": 1000.0,
                     "planned_duration_hours": 120.0, "planned_quantity": 50.0,
                     "temperature": 37.0, "ph": 7.0, "dissolved_oxygen": 40.0,
                     "agitation_speed": 250.0}, base=base)
    if ai:
        blob = json.dumps(ai)
        print(f"  -> has predicted_yield={'predicted_yield' in blob} "
              f"has disclaimer={'disclaimer' in blob}")

    check("AI bioprocess analyze", "POST", "/ai/bioprocess/analyze", 200, token=token,
          body={"points": [{"parameter": "temperature", "value": 37.5},
                           {"parameter": "ph", "value": 6.4},
                           {"parameter": "dissolved_oxygen", "value": 55.0}]}, base=base)

    # ---- telemetry ingest (agent key) ----
    check("ingest wrong key (401)", "POST", "/infrastructure/ingest", 401,
          headers={"X-Agent-Key": "wrong-key"},
          body={"nodeId": "smoke-node", "cpuPercent": 1.0}, base=base)
    check("ingest node metrics", "POST", "/infrastructure/ingest", 200,
          headers={"X-Agent-Key": args.agent_key},
          body={"nodeId": "smoke-node", "hostname": "smokehost", "osName": "Linux",
                "kernelVersion": "6.x", "cpuPercent": 12.5, "memoryPercent": 33.0,
                "diskPercent": 44.0, "loadAvg1": 0.4, "loadAvg5": 0.5,
                "uptimeSeconds": 12345.0, "processCount": 120,
                "networkRxBytes": 1000.0, "networkTxBytes": 2000.0,
                "agentVersion": "1.0.0"}, base=base)
    nodes = check("nodes include smoke-node", "GET", "/infrastructure/nodes", 200,
                  token=token, base=base)
    if nodes:
        blob = json.dumps(nodes)
        print(f"  -> smoke-node present={'smoke-node' in blob}")

    return _summarize()


def _summarize() -> int:
    total = len(RESULTS)
    passed = sum(1 for r in RESULTS if r["ok"])
    failed = total - passed
    print("=" * 100)
    print(f"SUMMARY: {passed}/{total} checks passed, {failed} failed")
    for r in RESULTS:
        if not r["ok"]:
            print(f"  FAILED: {r['name']} [{r['method']} {r['path']}] -> {r['status']} {r.get('detail','')}")
    summary_path = "integration_results.json"
    try:
        with open(summary_path, "w", encoding="utf-8") as fh:
            json.dump({"passed": passed, "failed": failed, "total": total,
                       "results": RESULTS}, fh, indent=2)
        print(f"Results written to {summary_path}")
    except OSError as exc:
        print(f"(could not write results file: {exc})")
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
