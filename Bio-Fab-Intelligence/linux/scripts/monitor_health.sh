#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - service health check
# Verifies backend, AI service and (optionally) MQTT broker reachability.
# Exits non-zero if any required check fails (suitable for systemd/cron).
# =====================================================================
set -uo pipefail

BACKEND_URL="${BIOFAB_BACKEND_URL:-http://localhost:8080}"
AI_URL="${AI_SERVICE_URL:-http://localhost:8000}"
MQTT_HOST="${MQTT_HOST:-localhost}"
MQTT_PORT="${MQTT_PORT:-1883}"

fail=0

check_http() {
    local name="$1" url="$2"
    if curl -fsS --max-time 5 "${url}" >/dev/null 2>&1; then
        echo "[OK]   ${name}: ${url}"
    else
        echo "[FAIL] ${name}: ${url}"
        fail=1
    fi
}

check_http "backend-health" "${BACKEND_URL}/actuator/health"
check_http "ai-health" "${AI_URL}/ai/v1/health"

if command -v nc >/dev/null 2>&1; then
    if nc -z -w3 "${MQTT_HOST}" "${MQTT_PORT}"; then
        echo "[OK]   mqtt: ${MQTT_HOST}:${MQTT_PORT}"
    else
        echo "[WARN] mqtt unreachable: ${MQTT_HOST}:${MQTT_PORT}"
    fi
fi

exit "${fail}"
