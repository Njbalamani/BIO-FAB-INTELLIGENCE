# BioFab Intelligence

**AI-assisted bioprocess monitoring and analytics — complete technical documentation.**

An end-to-end reference platform that models upstream biomanufacturing (facilities → production
lines → bioreactors → fermentation runs → batches) and layers explainable machine-learning
predictions and infrastructure telemetry on top of a secure REST API and a React dashboard.

> **Synthetic data only.** Every operational record is simulated and clearly labelled. The ML
> models are trained on synthetic data. This project is **not** a GMP-validated system, is **not**
> a qualified medical/pharmaceutical tool, and is **not** connected to real laboratory or
> manufacturing equipment. See [docs/SECURITY.md](docs/SECURITY.md) and
> [docs/AI_MODEL_DOCUMENTATION.md](docs/AI_MODEL_DOCUMENTATION.md).

---

## Table of contents

1. [Introduction](#1-introduction)
2. [Problem statement](#2-problem-statement)
3. [Objectives](#3-objectives)
4. [Proposed solution](#4-proposed-solution)
5. [Features](#5-features)
6. [Technology stack](#6-technology-stack)
7. [System architecture](#7-system-architecture)
8. [Frontend architecture](#8-frontend-architecture)
9. [Backend architecture](#9-backend-architecture)
10. [AI / ML architecture](#10-ai--ml-architecture)
11. [Bioprocess & biological data processing](#11-bioprocess--biological-data-processing)
12. [Biomanufacturing workflow](#12-biomanufacturing-workflow)
13. [Database architecture](#13-database-architecture)
14. [Module descriptions](#14-module-descriptions)
15. [User roles and permissions](#15-user-roles-and-permissions)
16. [Application workflow](#16-application-workflow)
17. [Data flow](#17-data-flow)
18. [API integrations](#18-api-integrations)
19. [Database design](#19-database-design)
20. [Prerequisites](#20-prerequisites)
21. [Environment configuration](#21-environment-configuration)
22. [Installation](#22-installation)
23. [Running the application](#23-running-the-application)
24. [API documentation](#24-api-documentation)
25. [Testing](#25-testing)
26. [Deployment](#26-deployment)
27. [Security considerations](#27-security-considerations)
28. [Data handling and validation](#28-data-handling-and-validation)
29. [Error handling and troubleshooting](#29-error-handling-and-troubleshooting)
30. [Future enhancements](#30-future-enhancements)
31. [Contributing](#31-contributing)
32. [Author](#32-author)
33. [License](#33-license)

---

## 1. Introduction

BioFab Intelligence is a four-tier platform built to demonstrate, in a technically honest way, how
a modern bioprocess data platform is composed:

- a **React SPA** for operators, analysts, managers and admins;
- a **Spring Boot REST API** for authentication, domain logic, auditing and AI orchestration;
- a **Python FastAPI ML service** that trains and serves explainable models;
- a **PostgreSQL / TimescaleDB** data layer with an optional **Redis** cache;
- an **edge / Linux tier** (MQTT sensor gateway and host monitor) that feeds telemetry.

The domain is modelled faithfully — with batch traceability, quality evaluation, deviations,
contamination alerts, materials and maintenance — while every data value remains synthetic.

## 2. Problem statement

Bioprocess teams generate high-volume time-series and structured data across many disconnected
tools. They need one secure view of batch progress, quality risk and asset health, plus predictive
insight that is *explainable* enough to be trusted. Assembling this requires integrating a web app,
an ML service and a data platform — a non-trivial full-stack engineering problem.

## 3. Objectives

- Provide a **consistent bioprocess domain model** with traceability across the upstream workflow.
- Enforce **secure, role-based access** with JWT authentication, refresh tokens and RBAC.
- Deliver **explainable AI** predictions with model versions, feature attributions and disclaimers.
- Ship a **reproducible, containerised architecture** with health checks and operational tooling.
- Remain **honest**: label synthetic data, degrade gracefully, and never fabricate insights.

## 4. Proposed solution

| Tier | Technology | Responsibility |
|------|-----------|----------------|
| Presentation | React 18, TypeScript, Vite, Tailwind, Recharts | Dashboard, CRUD, charts, role-aware navigation |
| Application | Java 21, Spring Boot 3.3, Spring Security, JPA | REST API, auth, domain, audit, AI proxy |
| Intelligence | Python 3.12, FastAPI, scikit-learn/XGBoost/SHAP | Model training, prediction, explainability |
| Data | PostgreSQL/TimescaleDB, Redis | Relational + time-series storage, caching |
| Edge/Ops | Python gateway & host monitor | MQTT bridging, host metrics ingest |

## 5. Features

- **Auth & RBAC** — access + refresh JWT, BCrypt(12) passwords, per-IP rate limiting, audit logging,
  five roles.
- **Domain modules** — facilities, production lines, bioreactors, fermentation runs, batches, raw
  materials (with low-stock), process parameters, process readings (time-series), quality
  measurements, deviations, contamination alerts, equipment, maintenance, notifications, analytics.
- **Explainable AI** — yield estimate, fermentation outcome, quality risk, equipment failure risk,
  anomaly detection and deviation suggestions. Each response includes model name/version, feature
  attributions (SHAP or feature importances) and a scientific disclaimer.
- **Analytics** — overview KPIs, production trends, quality & deviation summaries, AI health and
  prediction visibility.
- **Telemetry** — real JVM/host metrics via a key-protected ingest endpoint; MQTT sensor gateway
  with offline spooling.
- **Operations** — Docker Compose stack, health checks, backups/restore, log collection, systemd
  units, firewall and provisioning scripts.

## 6. Technology stack

**Frontend** — React 18 (component model), TypeScript 5.5 (type safety), Vite 5 (dev server +
build), Tailwind CSS (styling), Recharts (charts), Axios (HTTP), React Router (routing).

**Backend** — Java 21 (LTS), Spring Boot 3.3 (auto-configuration, DI), Spring Security (JWT, RBAC),
Spring Data JPA / Hibernate (persistence), Jakarta Bean Validation, springdoc OpenAPI (Swagger),
JJWT (tokens), Lombok, PostgreSQL & H2 drivers, Jackson Hibernate6 module (lazy-safe JSON).

**AI service** — Python 3.12, FastAPI + Uvicorn (async API), scikit-learn & XGBoost (models),
SHAP (explainability), pandas/NumPy (data), joblib (artifact persistence).

**Data & infrastructure** — PostgreSQL 16 + TimescaleDB 2.17, Redis 7, Eclipse Mosquitto 2.0,
Nginx, Docker / Docker Compose.

**Edge/ops** — Python `paho-mqtt`/`psutil` agents, shell scripts, systemd units.

## 7. System architecture

BioFab Intelligence is organised into four tiers plus an edge tier. The frontend is served by Nginx
and proxies `/api` to the backend. The backend persists via JPA to PostgreSQL/TimescaleDB, optionally
caches in Redis, and calls the AI service over HTTP. Edge components post sensor and host telemetry.

```mermaid
flowchart LR
    subgraph Client
        SPA[React SPA]
    end
    subgraph Edge
        MQ[MQTT Broker]
        GW[MQTT Gateway]
        MON[Host Monitor]
    end
    subgraph Platform
        NG[Nginx]
        API[Spring Boot API]
        AI[FastAPI AI]
    end
    subgraph Data
        DB[(PostgreSQL/TimescaleDB)]
        RC[(Redis)]
    end
    SPA -->|HTTPS JWT| NG --> API
    API --> DB
    API --> RC
    API -->|HTTP| AI
    GW --> MQ
    GW -->|ingest| API
    MON -->|ingest| API
```

Detailed diagrams (component, sequence, use-case, deployment, ER, data-flow, AI workflow) are in
[docs/SYSTEM_DESIGN.md](docs/SYSTEM_DESIGN.md) and [docs/DATA_FLOW.md](docs/DATA_FLOW.md); Mermaid
sources are in [docs/images/](docs/images/). The narrative is in
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## 8. Frontend architecture

`frontend/src`:

- **`main.tsx` / `App.tsx`** — bootstrap, providers and routing. `ProtectedRoute` guards
  authenticated areas; a `RoleGuard` wrapper restricts admin/manager pages.
- **`context/AuthContext.tsx`** — login/refresh/logout, token storage and role helpers
  (`hasRole`, `isAdmin`, …).
- **`lib/api.ts`** — single Axios client: attaches the bearer token, transparently refreshes on
  `401`, emits a `biofab:unauthorized` event to force logout, and normalises error messages.
- **`lib/types.ts`** — TypeScript mirrors of backend DTOs. **`lib/hooks.ts`** — `useApi<T>` fetch hook.
- **`components/`** — `Layout` (grouped sidebar, synthetic-data banner), `ui.tsx` primitives,
  `ProtectedRoute`.
- **`pages/`** — one feature page per domain area (Dashboard, Batches, Bioreactors, Fermentation,
  Quality, Deviations, Contamination, Equipment, Maintenance, Materials, Sensors,
  ProcessParameters, ProductionLines, Facilities, Telemetry, Infrastructure, Analytics, AI Insights,
  Notifications, Users, Profile, Login).

The build performs a strict `tsc -b` type-check before bundling, so type errors fail the build.

## 9. Backend architecture

`backend/src/main/java/com/biofab` is layered **controller → service → repository → domain**:

- **`config/`** — `SecurityConfig` (stateless JWT, method/web rules, CORS, JSON 401/403),
  `JacksonConfig` (Hibernate6 module; lazy relations serialise as ids), `WebConfig`.
- **`security/`** — `JwtAuthenticationFilter`, `JwtService`, `CustomUserDetailsService`,
  `UserPrincipal`, `RateLimitFilter`.
- **`controller/`** — thin, validated REST controllers under `/api/v1/*` (one per module).
- **`service/`** — business logic: `AuthService`, `AnalyticsService`, `AiClientService` (HTTP proxy
  with graceful degradation), `AuditService`.
- **`domain/entity` + `domain/enums`** — JPA entities and enumerations.
- **`repository/`** — Spring Data JPA repositories.
- **`common/`** — uniform `ApiResponse<T>` envelope, `PageResponse<T>`, exception types and
  `GlobalExceptionHandler`.
- **`bootstrap/DataSeeder`** — populates internally-consistent synthetic demo data when
  `biofab.seed.enabled=true`.
- **`dto/`** — request/auth payloads.

## 10. AI / ML architecture

The FastAPI service (`ai-service/app`) exposes endpoints under `/ai/v1`. On startup its `lifespan`
handler trains every model on synthetic data (`ml_core.ModelRegistry.train_all()`), caching and
(persisting) artifacts via joblib under `ai-service/artifacts/`.

Models: **yield regressor**, **fermentation-outcome classifier**, **quality classifier**,
**equipment-failure classifier**, and an **IsolationForest anomaly detector**. XGBoost is used when
installed, with a scikit-learn gradient-boosting fallback. Predictions return feature attributions
(SHAP when available, else feature importances) plus a scientific disclaimer. The backend reaches
the service through `AiClientService` (configurable `AI_SERVICE_URL`) and degrades gracefully when
it is unavailable.

## 11. Bioprocess & biological data processing

The biological signal modelled here is **process time-series** captured per bioreactor/fermentation
run — temperature (°C), pH, dissolved oxygen (%), agitation speed (rpm), pressure (bar) — plus
**quality parameters** evaluated against limits (purity, titer, aggregation, endotoxin, pH). The
seeder generates realistic trajectories with noise and drift, marks rare anomalies, and derives
pass/fail quality status by comparing measurements against configured limits.

> Scope note: this is **simulated** bioprocess data. There is **no** integration with real
> laboratory instruments, bioreactor control systems or wet-lab hardware. The platform models the
> data and decisions around bioprocessing, not physical biology.

## 12. Biomanufacturing workflow

The domain models upstream biomanufacturing as: **facility → production line → bioreactor →
fermentation run → production batch → quality measurement**, with **raw materials** consumed,
**process parameters** defined per run, **deviations** and **contamination alerts** raised against
equipment/runs, and **maintenance** scheduled for assets. Batches progress through statuses
(e.g. planned → in-progress → completed → released/rejected) with traceability to their run, line,
inputs and quality results. See [docs/BIOPROCESS_WORKFLOW.md](docs/BIOPROCESS_WORKFLOW.md).

## 13. Database architecture

- **PostgreSQL** holds relational entities; **TimescaleDB** converts `process_readings` into a
  hypertable with retention/compression policies for high-volume time-series.
- Canonical schema: [`database/migrations/V1__init_schema.sql`](database/migrations/V1__init_schema.sql);
  hypertable setup: [`V2__timescale_hypertable.sql`](database/migrations/V2__timescale_hypertable.sql);
  reference data: [`seed/seed_reference.sql`](database/seed/seed_reference.sql).
- In the container stack the application owns schema creation via Hibernate (`ddl-auto=update`);
  the SQL files are the canonical reference for manual/Timescale provisioning.
- Relationships are documented in [`database/diagrams/er_diagram.mermaid`](database/diagrams/er_diagram.mermaid)
  and [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md).

## 14. Module descriptions

| Module | Purpose |
|--------|---------|
| Auth | Register, login, refresh, profile, password; issues JWTs |
| Users / Admin | User administration, roles, audit logs, stats |
| Facilities | Physical sites and capacity |
| Production lines | Line definitions under facilities |
| Bioreactors | Vessels with capacity, model, calibration, run hours |
| Fermentation | Runs (organism, medium, product, timing) |
| Batches | Production batches with traceability and yield |
| Materials | Raw materials, stock levels, low-stock alerts, usage |
| Process parameters | Targets/limits per run |
| Process readings | Time-series telemetry and analytics |
| Quality | Measurements, limits and pass/fail evaluation |
| Deviations | Recorded process deviations and status |
| Contamination | Contamination alerts |
| Equipment / Maintenance | Assets, health, maintenance scheduling |
| Analytics | KPIs, trends, summaries |
| AI proxy | Forwards prediction requests to the ML service |
| Infrastructure | Host/JVM metrics and agent ingest |
| Notifications | User notifications and unread counts |

## 15. User roles and permissions

| Role | Typical access |
|------|----------------|
| `ADMIN` | Full access, including `/admin/**` (users, audit logs, stats) |
| `MANAGER` | Broad read/write across operations; approvals; limited admin |
| `OPERATOR` | Day-to-day operational writes (runs, readings, quality) |
| `ANALYST` | Read access, analytics and AI insights |
| `VIEWER` | Read-only access |

Authorization combines URL rules (`SecurityConfig`) and method-level `@PreAuthorize` checks.
Seeded demo accounts exist in [docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md).

## 16. Application workflow

1. A user signs in; the SPA stores access + refresh tokens and attaches them to API calls.
2. The user navigates the dashboard; the SPA requests aggregated analytics.
3. For operational actions, the SPA posts validated payloads; the backend enforces RBAC, applies
   business rules, persists via JPA, and writes an audit entry.
4. For predictions, the backend proxies to the AI service; explanations and disclaimers are returned.
5. Telemetry agents post host/sensor metrics through a key-protected ingest path.

## 17. Data flow

Data sources (UI input, host monitor, MQTT gateway) → validation (Bean Validation / payload checks)
→ processing (services, domain rules) → analysis (analytics aggregation, AI predictions) → storage
(PostgreSQL/TimescaleDB) → output (JSON envelope rendered by the SPA). See
[docs/DATA_FLOW.md](docs/DATA_FLOW.md) for the diagrammed flow.

## 18. API integrations

- **Frontend → Backend**: REST + JSON over `/api/v1`, bearer JWT, Nginx reverse proxy.
- **Backend → AI service**: HTTP/JSON to `/ai/v1/*`, configured by `AI_SERVICE_URL`.
- **Agents → Backend**: `POST /api/v1/infrastructure/ingest` with `X-Agent-Key`.
- **Edge gateway → Backend**: sensor readings via the API (after MQTT subscription).

## 19. Database design

Entities include `users`, `roles`, `facilities`, `production_lines`, `bioreactors`,
`process_sensors`, `process_readings` (hypertable), `fermentation_runs`, `process_parameters`,
`production_batches`, `raw_materials`, `material_usage`, `quality_measurements`,
`process_deviations`, `contamination_alerts`, `equipment`, `equipment_maintenance`,
`notification`, `audit_logs`, `production_metrics`, `node_metrics`, `yield_predictions`. See
[docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) and the ER diagram.

## 20. Prerequisites

- **Docker + Docker Compose** (recommended path), or
- **JDK 21**, **Python 3.12**, **Node 20+**, and a **PostgreSQL/TimescaleDB** instance for local run.

## 21. Environment configuration

Copy `.env.example` to `.env` and edit before running Compose:

| Variable | Purpose |
|----------|---------|
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | Database credentials |
| `JPA_DDL_AUTO` | Hibernate schema strategy (`update`) |
| `REDIS_HOST` / `REDIS_PORT` / `CACHE_TYPE` | Cache configuration |
| `JWT_SECRET`, `JWT_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS` | Token settings |
| `CORS_ORIGINS` | Allowed browser origins |
| `AI_SERVICE_URL` | Backend → AI service URL |
| `MONITOR_AGENT_KEY` | Shared key for telemetry ingest |
| `SEED_ENABLED` | Enable synthetic demo seeding |
| `RATE_LIMIT_RPM` | Per-IP request limit |

Never commit the real `.env`; only `.env.example` is tracked.

## 22. Installation

### Docker Compose (recommended)

```bash
cp .env.example .env        # edit secrets
docker compose up --build
```

### Local development

```bash
# Backend
cd backend && mvn spring-boot:run          # needs JDK 21 + a reachable PostgreSQL

# AI service
cd ai-service && pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000

# Frontend
cd frontend && npm ci && npm run dev        # http://localhost:5173, proxies /api → :8080
```

Step-by-step details and troubleshooting are in [docs/INSTALLATION.md](docs/INSTALLATION.md).

## 23. Running the application

With Compose: frontend at `http://localhost:8088`, API at `http://localhost:8080`
(Swagger at `/swagger-ui.html`), AI health at `http://localhost:8000/ai/v1/health`.

Seeded demo accounts (change in production): `admin/Admin@12345`, `manager/Manager@12345`,
`operator/Operator@12345`, `analyst/Analyst@12345`, `viewer/Viewer@12345`.

## 24. API documentation

The live OpenAPI/Swagger UI is served at `/swagger-ui.html` (JSON at `/v3/api-docs`). The written
reference — endpoints, request/response shapes, auth and example calls — is
[docs/API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md).

## 25. Testing

```bash
# Backend (JUnit 5, H2 test profile)
mvn -f backend/pom.xml test

# AI service (pytest)
cd ai-service && python -m pytest tests -q

# Frontend (type-check + production build)
cd frontend && npm ci && npm run build

# Live HTTP integration smoke test (backend + AI + Postgres running)
python tests/integration/http_smoke.py --base http://127.0.0.1:8080/api/v1 --agent-key <key>
```

Verified status: **13/13** backend tests, **10/10** AI tests, a clean frontend production build, and
a **47/47** live integration smoke run. See [docs/TESTING.md](docs/TESTING.md).

## 26. Deployment

Docker Compose brings up TimescaleDB, Redis, Mosquitto, the AI service, the backend and the Nginx
frontend. The backend is health-checked and the frontend depends on it. For hardened host
deployment, use the Linux toolkit in [`linux/`](linux/): provisioning, deployment, systemd units,
backups, health checks and firewall setup. See [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) and
[docs/LINUX_OPERATIONS.md](docs/LINUX_OPERATIONS.md).

## 27. Security considerations

- JWT access + refresh tokens; BCrypt(12) password hashing; stateless sessions.
- Role-based authorization at both URL and method level; admin-only `/admin/**`.
- Per-IP rate limiting; CORS allow-list; JSON 401/403 handling.
- Agent-key protected telemetry ingest; audit logging of privileged operations.
- Secrets supplied via environment variables; `.env` is git-ignored.

This is a reference system and has **not** undergone a formal security/pen-test or GMP validation.
See [docs/SECURITY.md](docs/SECURITY.md) and the root [SECURITY.md](SECURITY.md).

## 28. Data handling and validation

- **Validation**: Jakarta Bean Validation on request DTOs; smoke tests assert 400 on invalid payloads.
- **Envelope**: all responses use `ApiResponse<T>` (`success`, `message`, `data`, `timestamp`).
- **Honesty**: all seeded data is synthetic and labelled; AI responses carry disclaimers; the
  platform does not fabricate predictions when the model lacks a basis.
- **Persistence**: relational data in PostgreSQL; readings in a TimescaleDB hypertable.

## 29. Error handling and troubleshooting

- `GlobalExceptionHandler` maps validation (400), auth (401), forbidden (403), not-found (404),
  `ResponseStatusException` (preserves status) and unexpected errors (500) to a consistent JSON body.
- **Backend unreachable from SPA**: confirm Nginx proxies `/api` and the backend is healthy at
  `/actuator/health`.
- **AI unavailable**: the proxy degrades gracefully; check `AI_SERVICE_URL` and `/ai/v1/health`.
- **DB connection errors**: verify `DB_URL`/credentials and that TimescaleDB is healthy.
- See [docs/INSTALLATION.md](docs/INSTALLATION.md) for more.

## 30. Future enhancements

- Add UI-level end-to-end tests (Playwright/Cypress) and real screenshots.
- Persist and version ML models in a registry; add drift monitoring.
- Expand TimescaleDB continuous aggregates and retention tuning.
- Optional OAuth2/OIDC identity provider integration.
- Richer alerting/notification channels.

## 31. Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and
[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md). Release history is in [CHANGELOG.md](CHANGELOG.md).

## 32. Author

**N J Bala Manikantan**

## 33. License

Released under the [MIT License](LICENSE). Copyright (c) 2026 N J Bala Manikantan.
