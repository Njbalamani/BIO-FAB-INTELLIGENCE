#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - log collection
# Gathers systemd journal logs and app logs into a single archive.
# =====================================================================
set -euo pipefail

OUT_DIR="${OUT_DIR:-/var/log/biofab/bundles}"
mkdir -p "${OUT_DIR}"
TS="$(date +%Y%m%d_%H%M%S)"
BUNDLE="${OUT_DIR}/biofab_logs_${TS}.tar.gz"
STAGE="$(mktemp -d)"
trap 'rm -rf "${STAGE}"' EXIT

for svc in biofab-gateway biofab-monitor biofab-backup biofab-sync; do
    journalctl -u "${svc}" --no-pager --since "2 days ago" > "${STAGE}/${svc}.log" 2>/dev/null || true
done

journalctl --no-pager --since "2 days ago" -p warning > "${STAGE}/system_warnings.log" 2>/dev/null || true
cp /var/log/biofab/*.log "${STAGE}/" 2>/dev/null || true

tar -czf "${BUNDLE}" -C "${STAGE}" .
echo "Log bundle created: ${BUNDLE}"
find "${OUT_DIR}" -name 'biofab_logs_*.tar.gz' -type f -mtime +30 -delete
