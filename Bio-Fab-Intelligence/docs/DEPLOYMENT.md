# Deployment

Two supported paths: **Docker Compose** (recommended) and **manual / VM**. TLS termination and a
reverse proxy are expected in front of the stack for anything beyond local use.

## 1. Docker Compose (recommended)

### Prerequisites
- Docker Engine 24+ with Compose v2
- ~4 GB RAM free, ~5 GB disk

### Steps
```bash
cp .env.example .env
# edit .env: set strong POSTGRES_PASSWORD, JWT_SECRET, MONITOR_AGENT_KEY, CORS_ORIGINS
docker compose up --build -d
docker compose ps
```

Services and ports:

| Service | Port | Notes |
|---------|------|-------|
| frontend (Nginx) | `8088:80` | Serves SPA, proxies `/api` → backend |
| backend | internal `8080` | Published only through Nginx |
| ai-service | internal `8000` | Trained on startup |
| timescaledb | internal `5432` | Volume `pgdata` |
| redis | internal `6379` | Cache |
| mqtt (Mosquitto) | `1883` (dev) | Remove public mapping in production |

Health: `docker compose ps` should show backend `healthy`; then open `http://localhost:8088`.

### First-run
1. Log in with a seeded demo account (see README), or register.
2. **Change/disable demo credentials**: set `SEED_ENABLED=false` for clean installs and create
   users through the admin UI.
3. Update `.env` secrets and restart: `docker compose up -d`.

### Apply Timescale hypertable (optional, recommended)
On a fresh volume the DB starts with the extension enabled. After the backend has created tables:
```bash
docker compose exec -T timescaledb psql -U biofab -d biofab \
  -f /docker-entrypoint-initdb.d/../../migrations/V2__timescale_hypertable.sql
```
(or mount/copy the file and run it). Without this step the app still works on plain PostgreSQL.

### Stop / reset
```bash
docker compose down            # keep volumes
docker compose down -v         # DESTROY data (fresh start)
```

## 2. Manual / VM deployment

### Backend
```bash
cd backend
mvn -DskipTests package
java -jar target/biofab-backend-1.0.0.jar
```
Env: `SPRING_PROFILE=prod`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`,
`CORS_ORIGINS`, `AI_SERVICE_URL`, `MONITOR_AGENT_KEY`, `SEED_ENABLED`, `RATE_LIMIT_RPM`.

### AI service
```bash
cd ai-service
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```
Keep it on a private network; the backend reaches it via `AI_SERVICE_URL`.

### Frontend
```bash
cd frontend
npm ci
npm run build        # outputs dist/
```
Serve `dist/` with Nginx (copy `frontend/nginx.conf` and adjust `proxy_pass` to your backend), and
add TLS (see below).

### Database
- PostgreSQL 14+ (TimescaleDB 2.x recommended). Create `biofab` DB/user.
- The app creates/updates tables (`ddl-auto=update`). Apply
  `database/migrations/V2__timescale_hypertable.sql` for time-series optimisation.

## 3. TLS / reverse proxy

Put TLS at the edge (Nginx, Caddy, or a cloud LB). Minimal Nginx:

```nginx
server {
  listen 443 ssl http2;
  server_name biofab.example.com;

  ssl_certificate     /etc/letsencrypt/live/biofab.example.com/fullchain.pem;
  ssl_certificate_key /etc/letsencrypt/live/biofab.example.com/privkey.pem;

  add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;

  location / {
    proxy_pass http://127.0.0.1:8088;
    proxy_set_header Host $host;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
  }
}
server { listen 80; server_name biofab.example.com; return 301 https://$host$request_uri; }
```

Set `CORS_ORIGINS=https://biofab.example.com`.

## 4. Edge / Linux agents

See `docs/LINUX_OPERATIONS.md` and `linux/documentation/`. Provision with
`linux/deployment/provision.sh`, install units with `linux/scripts/install.sh`, then configure
`/etc/biofab/gateway.env` and `/etc/biofab/monitor.env`.

## 5. Production checklist

- [ ] Strong, unique `POSTGRES_PASSWORD`, `JWT_SECRET`, `MONITOR_AGENT_KEY`
- [ ] `SEED_ENABLED=false` and demo users removed
- [ ] TLS enabled; HSTS + CSP configured; `CORS_ORIGINS` pinned to the real origin
- [ ] MQTT authenticated + TLS; `1883` not publicly exposed
- [ ] Database, Redis, AI, MQTT not reachable from the internet
- [ ] Backups scheduled and restore tested (`linux/scripts/backup.sh` / `restore.sh`)
- [ ] Monitoring/alerts on `/actuator/health` and `/ai/v1/health`
- [ ] Rate limits and log retention tuned; centralized logs configured
- [ ] Base images patched and scanned; non-root containers verified
- [ ] Swagger UI disabled/protected if not needed

> Reminder: this is a demo/reference system, not a validated manufacturing platform. Do not connect
> it to real equipment or use it for clinical/pharmaceutical decisions.
