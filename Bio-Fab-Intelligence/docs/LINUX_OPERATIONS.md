# Linux Operations

Operational guide for the edge and host services under `linux/`. Detailed runbooks live in
`linux/documentation/OPERATIONS.md` and `linux/documentation/SECURITY_HARDENING.md`.

## Components

| Path | What it does |
|------|--------------|
| `linux/gateway/mqtt_ingest.py` | MQTT → backend bridge; offline spool; JWT refresh; simulate mode |
| `linux/monitoring/system_monitor.py` | psutil host metrics → `/infrastructure/ingest` |
| `linux/scripts/backup.sh` | DB dump + config archive |
| `linux/scripts/restore.sh` | Restore from backup |
| `linux/scripts/collect_logs.sh` | Bundle journald/app logs for support |
| `linux/scripts/monitor_health.sh` | Curl health endpoints, alert on failure |
| `linux/scripts/sync_data.sh` | Push edge spool/data to central |
| `linux/scripts/ufw_setup.sh` | Baseline firewall |
| `linux/scripts/install.sh` | Install deps, users, dirs, units |
| `linux/services/*.service|*.timer` | systemd units for gateway/monitor/backup/sync |
| `linux/deployment/provision.sh` | Fresh-host provisioning |
| `linux/deployment/deploy.sh` | Deploy/update the stack |

## Install

```bash
sudo ./linux/deployment/provision.sh
sudo ./linux/scripts/install.sh
```

Then edit the environment files (see `linux/gateway/config.example.env` and
`linux/monitoring/config.example.env`), placing secrets under `/etc/biofab/` with `0600` perms.

## Services

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now biofab-monitor.service
sudo systemctl enable --now biofab-gateway.service
sudo systemctl enable --now biofab-backup.timer biofab-sync.timer
```

Check status/logs:

```bash
systemctl status biofab-gateway biofab-monitor
journalctl -u biofab-gateway -f
journalctl -u biofab-monitor --since "1 hour ago"
```

## Gateway configuration (`/etc/biofab/gateway.env`)

| Variable | Meaning |
|----------|---------|
| `API_BASE_URL` | Backend base URL, e.g. `https://biofab.example.com/api/v1` |
| `API_USERNAME` / `API_PASSWORD` | Service account used to obtain JWT |
| `MQTT_HOST` / `MQTT_PORT` | Broker endpoint |
| `MQTT_TOPIC` | Subscription wildcard (e.g. `biofab/+/telemetry`) |
| `SPOOL_PATH` | Offline spool file (`/var/lib/biofab/gateway_spool.jsonl`) |
| `BATCH_SIZE` / `FLUSH_INTERVAL` | Batching behaviour |
| `SIMULATE` | `true` to emit synthetic readings with no broker |

## Monitor configuration (`/etc/biofab/monitor.env`)

| Variable | Meaning |
|----------|---------|
| `API_BASE_URL` | Backend base URL |
| `INGEST_URL` | `/api/v1/infrastructure/ingest` |
| `MONITOR_AGENT_KEY` | Shared secret matching backend config |
| `NODE_ID` / `NODE_NAME` | Identity reported with samples |
| `INTERVAL_SECONDS` | Sampling interval |

## Health & monitoring

```bash
./linux/scripts/monitor_health.sh
curl -fsS https://biofab.example.com/actuator/health
curl -fsS http://localhost:8000/ai/v1/health
```

## Backup & restore

```bash
sudo ./linux/scripts/backup.sh                 # writes timestamped archive
sudo ./linux/scripts/restore.sh <archive>      # restores DB + config
```

The `biofab-backup.timer` runs backups on schedule; verify restores periodically.

## Logs

```bash
sudo ./linux/scripts/collect_logs.sh           # produces a support bundle
```

## Upgrade

```bash
sudo ./linux/deployment/deploy.sh              # pull/build/restart with health gating
```

## Troubleshooting

| Symptom | Check |
|---------|-------|
| Gateway not ingesting | `journalctl -u biofab-gateway`; broker reachability; JWT credentials |
| Spool growing | API down or auth failing; confirm `/health`, then spool replays |
| Infrastructure page empty | `biofab-monitor` running? `MONITOR_AGENT_KEY` matches backend? |
| 401 from API | Token expired/service account disabled |
| 429 responses | Rate limit (`RATE_LIMIT_RPM`) exceeded |
