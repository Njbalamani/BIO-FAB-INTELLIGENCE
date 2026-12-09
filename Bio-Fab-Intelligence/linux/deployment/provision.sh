#!/usr/bin/env bash
# =====================================================================
# BioFab Intelligence - Ubuntu Server provisioning
# Installs Docker Engine + Compose plugin, creates service user and dirs.
# Run as root once on a fresh Ubuntu Server 22.04/24.04 host.
# =====================================================================
set -euo pipefail

if [[ "${EUID}" -ne 0 ]]; then
    echo "Please run as root (sudo)."
    exit 1
fi

echo "Updating packages..."
apt-get update -y && apt-get upgrade -y
apt-get install -y ca-certificates curl gnupg lsb-release ufw jq git

echo "Installing Docker if missing..."
if ! command -v docker >/dev/null 2>&1; then
    install -m 0755 -d /etc/apt/keyrings
    curl -fsSL https://download.docker.com/linux/ubuntu/gpg | gpg --dearmor -o /etc/apt/keyrings/docker.gpg
    chmod a+r /etc/apt/keyrings/docker.gpg
    echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] \
https://download.docker.com/linux/ubuntu $(lsb_release -cs) stable" \
        > /etc/apt/sources.list.d/docker.list
    apt-get update -y
    apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
fi

echo "Creating service user and directories..."
id -u biofab >/dev/null 2>&1 || useradd --system --create-home --shell /usr/sbin/nologin biofab
usermod -aG docker biofab || true
mkdir -p /opt/biofab /etc/biofab /var/lib/biofab /var/backups/biofab /var/log/biofab
chown -R biofab:biofab /var/lib/biofab /var/log/biofab

echo "Provisioning complete. Next: copy the project to /opt/biofab/app, fill .env, run deploy.sh"
