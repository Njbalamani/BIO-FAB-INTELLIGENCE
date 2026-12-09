# Linux Edge Monitoring & Operations

This directory contains the Linux-side engineering for BioFab Intelligence:
sensor ingestion at the edge, host monitoring, automation and service mgmt.

## Layout
```
linux/
  gateway/        MQTT -> backend telemetry bridge (offline buffering + simulator)
  monitoring/     Host metrics agent -> backend /api/v1/infrastructure/ingest
  scripts/        backup, restore, log collection, health checks, UFW, install
  services/       systemd units + timers
  deployment/     Ubuntu provisioning and container deployment
  documentation/  operational runbooks
```

## Quick start (Ubuntu Server)
```bash
sudo ./linux/deployment/provision.sh
sudo ./linux/scripts/install.sh          # installs venvs + systemd units
sudo cp linux/gateway/config.example.env /etc/biofab/gateway.env
sudo cp linux/monitoring/config.example.env /etc/biofab/monitor.env
sudo editor /etc/biofab/gateway.env /etc/biofab/monitor.env
sudo systemctl restart biofab-gateway biofab-monitor
sudo systemctl status biofab-gateway biofab-monitor
```

## No real equipment? Use simulation
Set `SIMULATE=1` in `/etc/biofab/gateway.env`. The gateway then emits
**clearly-labelled synthetic telemetry** to the backend. No claim of real
equipment integration is made.

## Telemetry flow
```
Sensors --MQTT--> gateway/mqtt_ingest.py --HTTP--> /api/v1/process-parameters/readings/batch
                     |  (offline)                          (Java backend -> TimescaleDB)
                     +--> /var/lib/biofab/gateway_spool.jsonl
```
The spool is replayed automatically when the backend becomes reachable.

## Monitoring
`system_monitor.py` posts CPU/memory/disk/network/load/uptime to
`POST /api/v1/infrastructure/ingest` (header `X-Agent-Key`). The Java backend
exposes real host/JVM metrics at `GET /api/v1/infrastructure/system` and stored
agent nodes at `GET /api/v1/infrastructure/nodes`, which power the frontend
**Linux Infrastructure Monitoring** page.

## Security
See `documentation/SECURITY_HARDENING.md`. Key points: UFW default-deny, SSH
key-only auth, internal services not exposed publicly, secrets in
`/etc/biofab/*.env` (mode 0600), systemd sandboxing directives.
