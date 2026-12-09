# Changelog

All notable changes to BioFab Intelligence are documented here. The format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-09

### Added
- Four-tier platform: React SPA, Spring Boot API, FastAPI ML service, PostgreSQL/TimescaleDB.
- JWT authentication with access + refresh tokens, RBAC (`ADMIN`, `MANAGER`, `OPERATOR`, `ANALYST`,
  `VIEWER`), rate limiting and audit logging.
- Full upstream bioprocess domain: facilities, production lines, bioreactors, fermentation runs,
  batches, raw materials, process parameters and readings, quality, deviations, contamination,
  equipment and maintenance.
- Explainable AI: yield, fermentation outcome, quality risk, equipment failure, anomaly detection and
  deviation suggestions, with feature attributions and disclaimers.
- Analytics dashboard, telemetry ingest and MQTT edge gateway, Linux host monitor and ops scripts.
- Docker Compose stack with TimescaleDB, Redis, Mosquitto, backend, AI service and Nginx frontend.
- Backend unit/integration tests, AI service tests, frontend production build and a live HTTP
  integration smoke test.

### Fixed
- `GlobalExceptionHandler` now preserves `ResponseStatusException` status (401) and maps missing
  request parameters to 400 instead of 500.
- `GET /process-parameters` no longer requires `fermentationRunId` (lists all when omitted).
