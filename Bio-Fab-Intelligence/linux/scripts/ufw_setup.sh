#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - UFW firewall baseline
# Restricts inbound access to SSH and the Nginx reverse proxy only.
# Run as root on the Ubuntu Server host.
# =====================================================================
set -euo pipefail

if [[ "${EUID}" -ne 0 ]]; then
    echo "Please run as root (sudo)."
    exit 1
fi

SSH_PORT="${SSH_PORT:-22}"

echo "Configuring UFW firewall..."
apt-get update -y && apt-get install -y ufw

ufw default deny incoming
ufw default allow outgoing

ufw allow "${SSH_PORT}"/tcp comment 'SSH'
ufw allow 80/tcp comment 'HTTP (redirect to HTTPS)'
ufw allow 443/tcp comment 'HTTPS'

# Internal services should NOT be exposed publicly; they live on the Docker
# network behind Nginx. If you must expose MQTT, restrict to the edge subnet:
# ufw allow from 10.0.0.0/24 to any port 1883 proto tcp comment 'MQTT edge subnet'

ufw --force enable
ufw status verbose
echo "UFW configured. Remember to keep SSH open before enabling in production."
