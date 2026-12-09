# Linux Security Hardening

## SSH
```bash
sudo cp /etc/ssh/sshd_config /etc/ssh/sshd_config.bak
sudo sed -i 's/^#\?PermitRootLogin.*/PermitRootLogin no/'        /etc/ssh/sshd_config
sudo sed -i 's/^#\?PasswordAuthentication.*/PasswordAuthentication no/' /etc/ssh/sshd_config
sudo sed -i 's/^#\?PubkeyAuthentication.*/PubkeyAuthentication yes/'   /etc/ssh/sshd_config
sudo systemctl reload ssh
```
Use key-based authentication only. Distribute public keys out-of-band.

## Firewall (UFW)
Run `scripts/ufw_setup.sh`. Default deny inbound, allow only 22/tcp, 80/tcp,
443/tcp. Database, Redis, MQTT and internal API ports remain on the Docker
network and are never published to the host.

## File permissions
```bash
sudo chown root:root /etc/biofab/*.env
sudo chmod 600 /etc/biofab/*.env        # secrets readable only by root
sudo chown -R biofab:biofab /var/lib/biofab /var/log/biofab
```

## Environment variables
Secrets live in `/etc/biofab/*.env` and the root `.env`, both git-ignored.
Never bake secrets into images. Rotate `JWT_SECRET` and `MONITOR_AGENT_KEY`
on a schedule.

## Service sandboxing
systemd units use `NoNewPrivileges`, `PrivateTmp`, `ProtectSystem=full`,
`ProtectHome` and a read-only root where possible, with explicit
`ReadWritePaths`.

## Database
Use a dedicated, least-privilege DB role. Enable TLS for remote connections.
Take daily encrypted backups (see `backup.sh`) and test restores regularly.

## Container
Run containers as non-root where practical, pin image digests, and do not
publish internal service ports. Nginx is the only ingress.
