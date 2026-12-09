# Telemetry Architecture

BioFab ingests two independent telemetry streams:

1. **Process telemetry** — sensor readings for bioreactors (time-series), flowing through MQTT and
  /or the REST readings API into the `process_readings` hypertable.
2. **Host telemetry** — CPU/memory/disk/load of the servers running the stack, posted by a Linux
   monitor agent to a key-protected endpoint and shown on the Infrastructure page.

```
 Sensors (simulated)                     Linux host
      │                                      │ psutil
      ▼                                      ▼
 MQTT topic biofab/+/telemetry        system_monitor.py ──POST──┐
      │                                      X-Agent-Key        │
      ▼                                                         ▼
 mqtt_ingest.py  ──POST /process-parameters/readings/batch──▶  Backend
      │  (offline spool: JSONL)                                 │
      │                                                         ▼
      └──────────── JWT-authenticated ──────────────────▶  TimescaleDB
                                                          process_readings /
                                                          node_metrics
```

## Process telemetry path

- **Producers**: real devices or (in this demo) simulated publishers emit JSON to topics like
  `biofab/<bioreactorId>/telemetry`, each message carrying a batch of readings
  (`sensorType`, `value`, `unit`, `recordedAt`).
- **Gateway** (`linux/gateway/mqtt_ingest.py`):
  - Subscribes to the topic wildcard.
  - Aggregates readings into batches and POSTs to `/api/v1/process-parameters/readings/batch`.
  - Authenticates with a JWT obtained/refreshed via `/api/v1/auth`.
  - **Offline resilience**: if the API is unreachable, batches are appended to a JSONL spool
    (`/var/lib/biofab/gateway_spool.jsonl`) and replayed when connectivity returns.
  - Supports a **SIMULATE** mode that generates synthetic readings when no broker/sensors exist.
- **Direct ingest**: clients can also POST single (`/readings`) or batch (`/readings/batch`)
  readings with a JWT.
- **Storage**: `process_readings` is a TimescaleDB hypertable partitioned on `recorded_at`, with
  compression and retention policies (see `database/migrations/V2__timescale_hypertable.sql`).
- **Analytics**: `/process-parameters/analytics/{bioreactorId}?hours=` returns aggregated series for
  charts; the Telemetry and Process Parameters pages visualise recent readings.

## Host telemetry path

- **Agent** (`linux/monitoring/system_monitor.py`):
  - Samples CPU %, memory %, disk %, load average and uptime using `psutil` (with a `/proc`
    fallback).
  - POSTs to `/api/v1/infrastructure/ingest` with the header **`X-Agent-Key`**.
  - Runs every N seconds as the `biofab-monitor.service` systemd unit.
- **Ingest endpoint** is permitted without a user JWT but **validates `X-Agent-Key`** against
  `biofab.monitor.agent-key` (`MONITOR_AGENT_KEY`).
- **Storage**: `NodeMetric` rows hold the samples; the Infrastructure page reads `/infrastructure/system`
  (live JVM/host snapshot) and `/infrastructure/nodes` + `/nodes/{nodeId}/history`.

## Security & trust boundaries

| Stream | Auth | Notes |
|--------|------|-------|
| Process readings (JWT) | Bearer token | Gateway holds a service user's token; refresh on expiry |
| Host ingest | `X-Agent-Key` | Shared secret; rotate via `MONITOR_AGENT_KEY`; restrict network access |
| MQTT broker | Network-level (`allow_anonymous` in dev) | Enable auth + TLS in production |

## Operational guidance

- Keep the broker and agents on a private network; do not expose `1883` publicly.
- Size the spool directory for expected offline windows; monitor spool size.
- Watch ingest rate limits (`RATE_LIMIT_RPM`) under high sensor frequency.
- Apply Timescale retention to bound storage; export long-term history if required.

See `docs/LINUX_OPERATIONS.md` and `linux/documentation/OPERATIONS.md` for runbooks.
