# Testing

The project ships automated tests for the backend and AI service, plus a type-checked production
frontend build. All tests run against **synthetic data** and an in-memory/test database — no
external services required.

## Backend (`backend/`, Java 21 + JUnit 5 / Spring Boot Test)

Run:
```bash
mvn -f backend/pom.xml test
# or, from backend/
./mvnw test
```

Test profile uses H2 in PostgreSQL mode with `create-drop` and **seeding disabled**, so tests are
isolated and deterministic. Authentication in integration tests uses **real JWTs** (register +
login), not mock users.

Test classes (`backend/src/test/java/com/biofab/...`):

| Test | Focus |
|------|-------|
| `BioFabApplicationTests` | Context loads (wiring/smoke) |
| `auth/AuthFlowIntegrationTest` | Register → login → refresh, token validity, bad credentials |
| `security/AuthorizationIntegrationTest` | Role enforcement: anonymous 401, forbidden 403, admin-only paths |
| `workflow/BatchWorkflowIntegrationTest` | Create run/batch, status transitions, traceability |
| `quality/QualityEvaluationTest` | Quality measurement logic / pass-fail evaluation |
| `ai/AiClientServiceTest` | AI client behaviour incl. graceful handling when the ML service is unavailable |

Expected: **13 tests, all passing**. Run a single class with
`mvn -Dtest=AuthorizationIntegrationTest test`.

Notes:
- The test `application.yml` sets `biofab.monitor.agent-key: test-agent-key` and
  `biofab.seed.enabled: false`.
- H2 reserved-word conflicts were resolved with explicit column names
  (`ProcessReading.value → reading_value`, `AuditLog.timestamp → event_time`).

## AI service (`ai-service/`, pytest)

Run:
```bash
cd ai-service
python -m pytest tests -q
```

Test files:

| File | Focus |
|------|-------|
| `tests/test_models.py` | Model training/prediction: yield, fermentation, quality, equipment, anomaly; output shapes & bounds |
| `tests/test_api.py` | FastAPI endpoints under `/ai/v1/*`: health, models, prediction contracts, disclaimers |

Expected: **10 tests, all passing**. Models train on synthetic data at startup (seeded, fast).

## Frontend (`frontend/`, TypeScript + Vite)

The build performs a strict type-check (`tsc -b`) before bundling:
```bash
cd frontend
npm ci
npm run build       # tsc -b && vite build
```

A clean build verifies components, hooks, API client, types and routing compile and bundle. The
output is written to `frontend/dist/`. (Add Vitest/Playwright for UI-level tests as a next step —
not included by default.)

## Full verification (suggested)

```bash
# 1) Backend
mvn -f backend/pom.xml test

# 2) AI service
cd ai-service && python -m pytest tests -q && cd ..

# 3) Frontend build
cd frontend && npm ci && npm run build && cd ..

# 4) Compose config sanity
docker compose config
```

## What is *not* tested

- No browser end-to-end tests (no Playwright/Cypress suite).
- No load/performance testing.
- No real external integration tests (actual MQTT broker, TimescaleDB, hardware).
- AI metrics are on synthetic hold-outs only and are not real-world performance claims.
