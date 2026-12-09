# Installation

Two supported paths: **Docker Compose** (recommended, self-contained) and **local development** for
running each service individually.

## Prerequisites

| Path | Requirements |
|------|--------------|
| Docker Compose | Docker Engine 24+ and Docker Compose v2 |
| Local dev | JDK 21, Maven 3.9+, Python 3.12, Node 20+, PostgreSQL/TimescaleDB (or Compose DB) |

## Option A — Docker Compose (recommended)

```bash
cp .env.example .env     # then edit secrets: JWT_SECRET, MONITOR_AGENT_KEY, POSTGRES_PASSWORD
docker compose up --build
```

Compose starts:

| Service | Port (host) | Notes |
|---------|-------------|-------|
| `frontend` (Nginx) | 8088 | Serves the SPA and proxies `/api` |
| `backend` | 8080 | Spring Boot API + Swagger UI + actuator |
| `ai-service` | 8000 | FastAPI ML service (`/ai/v1/health`) |
| `timescaledb` | (internal) | PostgreSQL + TimescaleDB |
| `redis` | (internal) | Cache |
| `mqtt` | 1883 | Mosquitto broker |

Verify:

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8000/ai/v1/health
```

Then open <http://localhost:8088> and sign in with a seeded account.

Seeded demo accounts (change in production):

| Username | Password | Role |
|----------|----------|------|
| `admin` | `Admin@12345` | ADMIN |
| `manager` | `Manager@12345` | MANAGER |
| `operator` | `Operator@12345` | OPERATOR |
| `analyst` | `Analyst@12345` | ANALYST |
| `viewer` | `Viewer@12345` | VIEWER |

## Option B — Local development

### 1. Database

Run PostgreSQL/TimescaleDB via Compose, or point the backend at an existing instance:

```bash
# Minimal DB only
docker compose up -d timescaledb redis
```

The backend creates schema automatically (`ddl-auto=update`) and seeds synthetic data when
`biofab.seed.enabled=true`.

### 2. AI service

```bash
cd ai-service
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

Models train on startup on synthetic data.

### 3. Backend

```bash
cd backend
mvn spring-boot:run
```

Environment variables (all optional locally; defaults target `localhost`):

```bash
DB_URL=jdbc:postgresql://localhost:5432/biofab
DB_USER=biofab
DB_PASSWORD=biofab
AI_SERVICE_URL=http://localhost:8000
MONITOR_AGENT_KEY=change-me-agent-key
SEED_ENABLED=true
JWT_SECRET=<at-least-32-bytes>
```

Runs on `http://localhost:8080`; Swagger UI at `/swagger-ui.html`.

### 4. Frontend

```bash
cd frontend
npm ci
npm run dev        # http://localhost:5173, proxies /api -> :8080
```

Production build:

```bash
npm run build      # tsc -b && vite build  -> dist/
```

## Environment variables

See [`.env.example`](../.env.example). Key variables:

| Variable | Description |
|----------|-------------|
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Database credentials |
| `JPA_DDL_AUTO` | Hibernate schema strategy (`update`) |
| `REDIS_HOST`, `REDIS_PORT`, `CACHE_TYPE` | Cache configuration |
| `JWT_SECRET`, `JWT_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS` | Token settings |
| `CORS_ORIGINS` | Allowed browser origins |
| `AI_SERVICE_URL` | Backend → AI service base URL |
| `MONITOR_AGENT_KEY` | Shared key for telemetry ingest |
| `SEED_ENABLED` | Seed synthetic demo data |
| `RATE_LIMIT_RPM` | Per-IP requests per minute |

## Troubleshooting

| Symptom | Likely cause / fix |
|---------|--------------------|
| `connection refused` from the API | DB not ready or wrong `DB_URL`; check `timescaledb` health |
| Login fails for demo user | Seeding disabled or DB pre-populated; set `SEED_ENABLED=true` on an empty DB |
| AI endpoints return unavailable | `AI_SERVICE_URL` wrong or AI service not running |
| Frontend can't reach API | Nginx `/api` proxy or CORS `CORS_ORIGINS` mismatch |
| Port already in use | Change the host port mapping or stop the conflicting process |
