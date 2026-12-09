# Security Policy

## Scope and status

BioFab Intelligence is a **reference / demonstration** platform. It is **not** a validated GMP
system and has **not** undergone a formal security audit, penetration test, or regulatory
qualification. Do not deploy it for regulated pharmaceutical production without an independent
security and compliance review.

The detailed threat model and controls are documented in
[docs/SECURITY.md](docs/SECURITY.md).

## Reporting a vulnerability

If you discover a security issue, please **do not open a public issue**. Instead, report it
privately to the project maintainer:

- **Maintainer:** N J Bala Manikantan

Please include:

- A description of the vulnerability and its impact.
- Steps to reproduce.
- Affected component (frontend / backend / ai-service / infrastructure).
- Any suggested remediation.

You will receive an acknowledgement and updates on remediation progress.

## Supported versions

| Version | Supported |
|---------|-----------|
| 1.0.x   | Yes       |

## Security-relevant configuration

- Always override default secrets: `JWT_SECRET`, `MONITOR_AGENT_KEY`, `POSTGRES_PASSWORD`.
- Keep `.env` out of version control (it is git-ignored).
- Restrict `CORS_ORIGINS` to trusted origins.
- Terminate TLS at the edge (reverse proxy / load balancer) in production.
