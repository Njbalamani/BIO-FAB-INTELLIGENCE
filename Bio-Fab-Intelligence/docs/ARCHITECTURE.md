# Architecture

BioFab Intelligence is a four-tier system: a React SPA, a Spring Boot API, a Python FastAPI
ML service, and a PostgreSQL/TimescaleDB data layer, with an edge/Linux telemetry tier feeding
sensor and host metrics into the API.

```
                       ┌───────────────────────────────┐
   Browser (SPA) ───▶  │  Nginx (frontend container)    │
                       │  serves React build, proxies   │
                       │  /api → backend:8080           │
                       └───────────────┬───────────────┘
                                       │ HTTP (JWT)
                       ┌───────────────▼───────────────┐        ┌──────────────────────┐
                       │  Spring Boot backend :8080     │  HTTP  │  FastAPI AI :8000     │
                       │  security, domain, REST,       │───────▶│  /ai/v1/* models      │
                       │  validation, audit             │        │  (trained on start)   │
                       └───┬───────────────┬────────────┘        └──────────────────────┘
                           │ JPA           │ metrics/cache
                  ┌────────▼──────┐  ┌─────▼──────┐
                  │ TimescaleDB / │  │   Redis    │
                  │ PostgreSQL    │  │ (cache)    │
                  └───────────────┘  └────────────┘
                           ▲
                           │ POST /infrastructure/ingest (X-Agent-Key)
              ┌────────────┴─────────────┐        ┌──────────────────────────┐
              │  Linux host monitor       │        │  MQTT broker (Mosquitto)  │
              │  (psutil → API)           │        │  ▲                        │
              └───────────────────────────┘        │  │ sensor topics          │
                                                   │  MQTT edge gateway ──────┘
                                                   │  (spool + API ingest)
```

## Components

### 1. Frontend (`frontend/`)
- **React 18 + TypeScript + Vite**, styled with **Tailwind CSS**, charts with **Recharts**.
- SPA with a shared `Layout` (grouped sidebar, synthetic-data banner) and feature pages for every
  domain area.
- `AuthContext` manages login/refresh/logout and role helpers; `ProtectedRoute` guards routes;
  `RoleGuard` (in `App.tsx`) restricts admin/manager pages.
- `src/lib/api.ts` is a single axios client: attaches the bearer token, transparently refreshes on
  `401`, emits a `biofab:unauthorized` event to force logout, and normalises error messages.
- `src/lib/types.ts` mirrors the backend DTOs; `useApi<T>` is a tiny data-fetching hook.

### 2. Backend (`backend/`)
- **Spring Boot 3.3 / Java 21**, layered into `controller → service → repository → domain`.
- **Security**: stateless JWT (access + refresh), `JwtAuthenticationFilter`, BCrypt(12) passwords,
  a `RateLimitFilter`, role-based method/web rules, CORS allow-list, JSON 401/403 handlers.
- **Common**: uniform `ApiResponse<T>` envelope, `PageResponse<T>`, `GlobalExceptionHandler`,
  `AuditService` writing `audit_logs`.
- **Services** encapsulate business logic (auth, analytics, AI proxying, auditing); controllers are
  thin and validated with Jakarta Bean Validation.
- **Seeding** (`DataSeeder`) populates synthetic demo data when `biofab.seed.enabled=true`.
- `ddl-auto=update` (prod) / `create-drop` (test, H2). Jackson serialises lazy relations as ids.

### 3. AI / ML service (`ai-service/`)
- **FastAPI** app exposing `/ai/v1/*`. On startup (`lifespan`) it trains four models on synthetic
  data and caches them (`ModelRegistry`), persisting via joblib when possible.
- Models: yield regressor, fermentation-outcome classifier, quality classifier, equipment-failure
  classifier, plus an IsolationForest anomaly detector. XGBoost is used when installed, else
  scikit-learn gradient boosting.
- Every response includes model name/version, feature attributions (SHAP if available, else feature
  importances) and a **scientific disclaimer**. See `docs/AI_MODEL_DOCUMENTATION.md`.

### 4. Data layer (`database/`)
- **PostgreSQL** for relational data; **TimescaleDB** hypertable for high-volume `process_readings`.
- `migrations/V1__init_schema.sql` defines all tables; `V2__timescale_hypertable.sql` converts the
  reading table to a hypertable and adds retention/compression policies; `seed/seed_reference.sql`
  holds reference data. `diagrams/er_diagram.mermaid` documents relationships.
- In the container stack the app owns schema creation (Hibernate); the SQL files are the canonical
  reference and the source for manual/Timescale setup.

### 5. Edge & operations (`linux/`)
- **MQTT gateway** (`gateway/mqtt_ingest.py`): subscribes to sensor topics, batches readings and
  posts to the backend; spools to disk when offline and replays on reconnect; refreshes JWT.
- **Host monitor** (`monitoring/system_monitor.py`): collects CPU/memory/disk/load via psutil and
  posts to `/api/v1/infrastructure/ingest` with a shared agent key.
- Shell toolkit (`scripts/`): backup, restore, log collection, health checks, data sync, firewall.
- **systemd units** (`services/`) run gateway, monitor, backup timer and sync timer.
- Deployment helpers (`deployment/`) provision and deploy on a fresh host.

## Request lifecycle (example: load dashboard)

1. SPA calls `GET /api/v1/analytics/overview` with the bearer token (proxied by Nginx to backend).
2. `JwtAuthenticationFilter` validates the token and sets the security context.
3. `AnalyticsController` → `AnalyticsService` aggregates counts/KPIs from repositories.
4. Response wrapped in `ApiResponse<T>` and rendered by the dashboard charts and stat cards.

## Design principles

- **Honesty over theatre** — synthetic data is labelled everywhere; AI output is scoped and
  qualified; no hardcoded success or fake integration.
- **Single envelope** — one response shape simplifies the client and error handling.
- **Least privilege** — explicit role checks on admin endpoints; agent-only telemetry ingest.
- **Operable by default** — health checks, structured logging, backups and hardened units ship
  with the system.
