#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - offline spool synchronisation
# Triggers the gateway to flush its local telemetry spool to the backend by
# restarting the gateway service (its startup + loop flush the spool).
# =====================================================================
set -euo pipefail

SPOOL="${SPOOL_PATH:-/var/lib/biofab/gateway_spool.jsonl}"

if [[ -f "${SPOOL}" ]]; then
    echo "Spool present: $(wc -l < "${SPOOL}") records"
else
    echo "No spool file present; nothing to sync."
fi

if systemctl is-active --quiet biofab-gateway; then
    echo "Gateway active; it flushes the spool automatically every 60s."
else
    echo "Starting gateway to replay spool..."
    systemctl start biofab-gateway
fi
