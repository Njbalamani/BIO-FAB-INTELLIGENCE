#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - restore a backup created by backup.sh
# Usage: ./restore.sh /var/backups/biofab/biofab_YYYYMMDD_HHMMSS.sql.gz
# =====================================================================
set -euo pipefail

BACKUP_FILE="${1:-}"
if [[ -z "${BACKUP_FILE}" || ! -f "${BACKUP_FILE}" ]]; then
    echo "Usage: $0 <backup.sql.gz>"
    exit 1
fi

DB_NAME="${DB_NAME:-biofab}"
DB_USER="${DB_USER:-biofab}"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"

echo "WARNING: this will overwrite data in database '${DB_NAME}'."
read -r -p "Type 'yes' to continue: " CONFIRM
if [[ "${CONFIRM}" != "yes" ]]; then
    echo "Aborted."
    exit 1
fi

echo "Restoring ${BACKUP_FILE} ..."
gunzip -c "${BACKUP_FILE}" | PGPASSWORD="${PGPASSWORD:-}" psql \
    -h "${DB_HOST}" -p "${DB_PORT}" -U "${DB_USER}" -d "${DB_NAME}" -v ON_ERROR_STOP=1

echo "Restore complete."
