# Security

BioFab is a demonstration platform, **not a validated or certified system**. This document
describes the security controls it implements, the trust boundaries, and the hardening you must
apply before any real use.

## Authentication & sessions

- **JWT** access tokens (default 60 min) and refresh tokens (default 7 days), HMAC-signed with
  `JWT_SECRET`. Tokens carry username, roles and expiry; `JwtAuthenticationFilter` validates them
  on every request.
- **Passwords** hashed with BCrypt (strength 12).
- **Refresh flow** via `POST /api/v1/auth/refresh`; the SPA transparently refreshes on `401` and
  forces logout via a `biofab:unauthorized` event when refresh fails.
- **Registration** (`POST /auth/register`) is public for onboarding but **downgrades self-registered
  ADMIN to MANAGER** so privilege cannot be self-granted; only an existing admin elevates roles.

## Authorization

- Role-based access via Spring Security method + web rules:
  `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_OPERATOR`, `ROLE_ANALYST`, `ROLE_VIEWER`.
- `/api/v1/admin/**` is **ADMIN only** (user management, role management, audit logs, stats).
- Public endpoints: `/actuator/health`, `/actuator/info`, Swagger (`/swagger-ui/**`,
  `/v3/api-docs/**`), `POST /auth/{register,login,refresh}`, `GET /auth/health`, and
  `POST /api/v1/infrastructure/ingest` (guarded by agent key).
- Everything else requires a valid token.
- The SPA hides `/users` from non-managers via a `RoleGuard`, but the API is the authority.

## Agent & telemetry ingest

- `POST /api/v1/infrastructure/ingest` trusts the **`X-Agent-Key`** header, compared to
  `biofab.monitor.agent-key` (`MONITOR_AGENT_KEY`). It is intentionally unauthenticated by JWT so
  agents need no user credentials, but it **must be network-restricted** and the key must be a long
  random value. Rotate by updating the backend env and each agent's `/etc/biofab/monitor.env`.
- MQTT brokers in the demo allow anonymous access; **production must enable authentication and
  TLS** and never expose `1883` publicly.

## Transport & browser controls

- CORS is an explicit allow-list (`CORS_ORIGINS`); credentials allowed; methods/headers limited.
- Nginx sets `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy` and
  gzips responses. Terminate TLS at Nginx/your ingress and add HSTS + a Content-Security-Policy.
- CSRF is disabled because the API is stateless (bearer tokens, no cookies); do not introduce
  cookie-based auth without re-enabling CSRF protection.

## Abuse protection & auditing

- **Rate limiting** via `RateLimitFilter` (`RATE_LIMIT_RPM`, default 240 req/min/IP).
- **Audit logging** (`AuditService` → `audit_logs`) records security-relevant actions
  (e.g. role changes, admin operations) with actor, action, resource and UTC time.
- Errors return generic messages; stack traces are never included in responses
  (`server.error.include-*: never`).

## Secrets & configuration

| Secret | Env var | Notes |
|--------|---------|-------|
| JWT signing key | `JWT_SECRET` | 32+ random bytes; rotate carefully (invalidates tokens) |
| Agent key | `MONITOR_AGENT_KEY` | Long random; shared with monitor agents |
| DB password | `DB_PASSWORD` / `POSTGRES_PASSWORD` | Strong, unique |
| Seed/admin password | (seeded) | Change immediately after first login |

- Never commit `.env`; `.gitignore` excludes it. Use a secret manager in production.
- The default `JWT_SECRET`/agent key in `application.yml` are **development placeholders** and must
  be overridden.
- Disable/rotate demo seed credentials before exposing the app (`SEED_ENABLED=false` and manage
  users explicitly).

## Container & network hardening

- Backend and AI images run as **non-root** users.
- Compose keeps the database, Redis, MQTT and AI on an internal network; only the frontend (80) and
  the broker (1883, dev) are published, and `1883` should be removed in production.
- Use `linux/scripts/ufw_setup.sh` for a baseline host firewall; restrict admin/ingest paths by
  source network.
- Keep base images patched; add image scanning to CI.

## Known limitations (by design of a demo)

- No MFA, SSO/OIDC, or account lockout.
- No encryption at rest configured by default (enable PostgreSQL TDE/disk encryption; use TLS to DB).
- Swagger is public; disable or protect it in production.
- No formal threat model, penetration testing, or compliance certification (SOC2/ISO/GMP/FDA).
- **Do not** use this system to control real bioprocess equipment or make clinical/pharmaceutical
  decisions.
