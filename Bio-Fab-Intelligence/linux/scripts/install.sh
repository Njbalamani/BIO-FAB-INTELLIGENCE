#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - install edge agents as systemd services
# Copies scripts to /opt/biofab, creates venvs and installs unit files.
# Run as root on the Ubuntu host.
# =====================================================================
set -euo pipefail

if [[ "${EUID}" -ne 0 ]]; then
    echo "Please run as root (sudo)."
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
INSTALL_DIR="/opt/biofab"
CONFIG_DIR="/etc/biofab"
DATA_DIR="/var/lib/biofab"
LOG_DIR="/var/log/biofab"

echo "Installing BioFab components from ${SCRIPT_DIR}"

apt-get update -y
apt-get install -y python3 python3-venv python3-pip jq curl

mkdir -p "${INSTALL_DIR}" "${CONFIG_DIR}" "${DATA_DIR}" "${LOG_DIR}"

# Gateway
install -m 0755 "${SCRIPT_DIR}/gateway/mqtt_ingest.py" "${INSTALL_DIR}/mqtt_ingest.py"
python3 -m venv "${INSTALL_DIR}/gateway-venv"
"${INSTALL_DIR}/gateway-venv/bin/pip" install --no-cache-dir -r "${SCRIPT_DIR}/gateway/requirements.txt"
[[ -f "${CONFIG_DIR}/gateway.env" ]] || cp "${SCRIPT_DIR}/gateway/config.example.env" "${CONFIG_DIR}/gateway.env"

# Monitor agent
install -m 0755 "${SCRIPT_DIR}/monitoring/system_monitor.py" "${INSTALL_DIR}/system_monitor.py"
python3 -m venv "${INSTALL_DIR}/monitor-venv"
"${INSTALL_DIR}/monitor-venv/bin/pip" install --no-cache-dir -r "${SCRIPT_DIR}/monitoring/requirements.txt"
[[ -f "${CONFIG_DIR}/monitor.env" ]] || cp "${SCRIPT_DIR}/monitoring/config.example.env" "${CONFIG_DIR}/monitor.env"

# Scripts
install -m 0755 "${SCRIPT_DIR}/scripts/"*.sh "${INSTALL_DIR}/"

# systemd units
install -m 0644 "${SCRIPT_DIR}/services/"*.service "${SCRIPT_DIR}/services/"*.timer /etc/systemd/system/
systemctl daemon-reload
systemctl enable --now biofab-monitor.service biofab-gateway.service
systemctl enable --now biofab-backup.timer biofab-sync.timer

echo "Installation complete. Edit /etc/biofab/*.env then: systemctl restart biofab-gateway biofab-monitor"
