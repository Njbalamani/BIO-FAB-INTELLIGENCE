#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - container stack deployment
# Builds images and starts the full stack with health checks.
# =====================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
cd "${ROOT_DIR}"

if [[ ! -f .env ]]; then
    echo "ERROR: .env not found. Copy .env.example to .env and configure it."
    exit 1
fi

echo "Building images..."
docker compose build

echo "Starting stack..."
docker compose up -d

echo "Waiting for services to become healthy..."
for i in $(seq 1 30); do
    healthy="$(docker compose ps --format json 2>/dev/null | grep -c '"Health":"healthy"' || true)"
    echo "  attempt ${i}: ${healthy} healthy containers"
    sleep 5
done

echo "Current status:"
docker compose ps

echo "Health probe:"
"${ROOT_DIR}/linux/scripts/monitor_health.sh" || echo "Some checks failed; inspect logs with: docker compose logs"
