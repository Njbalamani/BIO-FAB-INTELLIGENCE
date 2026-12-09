#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - PostgreSQL/TimescaleDB backup script
# Creates a compressed logical backup and prunes old backups.
# =====================================================================
set -euo pipefail

BACKUP_DIR="${BACKUP_DIR:-/var/backups/biofab}"
DB_NAME="${DB_NAME:-biofab}"
DB_USER="${DB_USER:-biofab}"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"

mkdir -p "${BACKUP_DIR}"
TS="$(date +%Y%m%d_%H%M%S)"
OUT="${BACKUP_DIR}/biofab_${TS}.sql.gz"

echo "[$(date -Is)] Starting backup of ${DB_NAME} -> ${OUT}"
PGPASSWORD="${PGPASSWORD:-}" pg_dump -h "${DB_HOST}" -p "${DB_PORT}" -U "${DB_USER}" -d "${DB_NAME}" \
    --no-owner --no-privileges | gzip -9 > "${OUT}"

# Verify gzip integrity
gzip -t "${OUT}"
echo "[$(date -Is)] Backup complete: ${OUT} ($(du -h "${OUT}" | cut -f1))"

# Prune old backups
find "${BACKUP_DIR}" -name 'biofab_*.sql.gz' -type f -mtime "+${RETENTION_DAYS}" -delete
echo "[$(date -Is)] Pruned backups older than ${RETENTION_DAYS} days"
