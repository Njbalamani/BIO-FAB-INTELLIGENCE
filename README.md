# BIO-FAB-INTELLIGENCE

**AI-assisted bioprocess monitoring and analytics — an end-to-end reference platform for upstream biomanufacturing.**

[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](./LICENSE)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F.svg)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-61DAFB.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.5-3178C6.svg)](https://www.typescriptlang.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.115-009688.svg)](https://fastapi.tiangolo.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL%20%2B%20TimescaleDB-16-336791.svg)](https://www.timescale.com/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED.svg)](https://docs.docker.com/compose/)

> **Demonstration / reference system.** All operational data is **synthetic / simulated**, and the
> ML models are trained on synthetic data only. This is **not** a validated GMP system and is not
> connected to real equipment. See [`docs/SECURITY.md`](Bio-Fab-Intelligence/docs/SECURITY.md) and
> [`docs/AI_MODEL_DOCUMENTATION.md`](Bio-Fab-Intelligence/docs/AI_MODEL_DOCUMENTATION.md).

---

## Overview

BIO-FAB-INTELLIGENCE models a realistic upstream biomanufacturing workflow end to end:
facilities → production lines → bioreactors → fermentation runs → batches, together with raw
materials, quality measurements, process deviations, contamination alerts, equipment and
maintenance. On top of that domain it layers **explainable machine-learning predictions** and
**live infrastructure telemetry**, exposed through a secure REST API and a modern React dashboard.

The project is intended as a portfolio-grade, technically honest reference implementation:
every architectural layer (SPA, API, ML microservice, time-series database, edge telemetry) is
implemented, containerised, documented and tested.

The complete application lives in the [`Bio-Fab-Intelligence/`](Bio-Fab-Intelligence/) directory.

## Problem statement

Bioprocess organisations generate large volumes of process, quality and equipment data across
disconnected tools. Operators often lack a single, secure view of batch progress, quality risk and
asset health, and predictive insight is usually either absent or a black box that cannot be trusted
in a regulated context. Building such a platform also requires tightly integrating a web
application, a data platform and machine-learning services.

## Objectives

- Provide a **unified bioprocess domain model** covering the full upstream workflow with traceability.
- Deliver **secure, role-based access** to data and operations via JWT authentication and RBAC.
- Offer **explainable AI** predictions (yield, fermentation outcome, quality risk, equipment failure,
  anomaly detection) with model versions, feature attributions and explicit disclaimers.
- Operate the system as a **reproducible, containerised stack** with database, cache, broker,
  observability and hardened Linux deployment tooling.
- Keep the implementation **honest**: synthetic data is labelled, and the system never fabricates
  insights when it has no basis.

## Proposed solution

BIO-FAB-INTELLIGENCE is a four-tier platform:

| Tier | Technology | Responsibility |
|------|-----------|----------------|
| Presentation | React 18 · TypeScript · Vite · Tailwind · Recharts | Dashboard, CRUD, charts, role-aware navigation |
| Application | Java 21 · Spring Boot 3.3 · Spring Security · JPA | REST API, auth, domain logic, auditing, AI proxy |
| Intelligence | Python 3.12 · FastAPI · scikit-learn / XGBoost · SHAP | Model training, prediction, explainability |
| Data | PostgreSQL · TimescaleDB · Redis | Relational + time-series storage, caching |

An edge/Linux tier adds an **MQTT gateway** and a **host monitor** that feed sensor and host
telemetry into the API.

## High-level architecture

```mermaid
flowchart TD
    User([Browser / SPA]) -->|HTTPS, JWT| Nginx[Nginx frontend container]
    Nginx -->|proxy /api| Backend[Spring Boot API]
    Backend -->|JPA| DB[(PostgreSQL / TimescaleDB)]
    Backend -->|cache| Redis[(Redis)]
    Backend -->|HTTP| AI[FastAPI AI service]
    Gateway[MQTT edge gateway] -->|sensor readings| MQTT[(Mosquitto broker)]
    Gateway -->|ingest| Backend
    Monitor[Linux host monitor] -->|POST /infrastructure/ingest| Backend
    AI -.->|model artifacts| AI
```

Full architecture, component, sequence and deployment diagrams live in
[`Bio-Fab-Intelligence/docs/`](Bio-Fab-Intelligence/docs/).

## Core features

- **Authentication & RBAC** — access + refresh JWTs, BCrypt passwords, per-IP rate limiting, audit
  logging, roles: `ADMIN`, `MANAGER`, `OPERATOR`, `ANALYST`, `VIEWER`.
- **Full bioprocess domain** — facilities, production lines, bioreactors, fermentation runs,
  production batches, raw materials & low-stock, process parameters & time-series readings,
  quality measurements, deviations, contamination alerts, equipment & maintenance, notifications.
- **Explainable AI** — yield estimation, fermentation-outcome prediction, quality risk, equipment
  failure risk, anomaly detection and deviation suggestions, each with model version, feature
  attributions and a scientific disclaimer.
- **Analytics dashboards** — KPIs, production trends, quality/deviations summaries, AI health,
  prediction visibility.
- **Live telemetry** — real JVM/host metrics, agent-key protected ingest, MQTT sensor bridging.
- **Operable** — Docker Compose stack, health checks, backups, log collection, systemd units,
  hardened Linux deployment scripts.

## Technology stack

| Layer | Stack |
|-------|-------|
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, Recharts, Axios, React Router |
| Backend | Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA, Bean Validation, springdoc OpenAPI, JJWT, Lombok |
| AI service | Python 3.12, FastAPI, scikit-learn, XGBoost, SHAP, pandas, NumPy, joblib |
| Database | PostgreSQL 16, TimescaleDB hypertables |
| Cache | Redis 7 |
| Messaging | Eclipse Mosquitto (MQTT) |
| Ops / Edge | Python gateway & monitor, systemd units, shell toolkit |
| Deployment | Docker Compose, Nginx |

## Screenshots

The dashboard, CRUD pages and AI insights are generated from the running application. UI capture
placeholder assets are located in [`Bio-Fab-Intelligence/docs/images/`](Bio-Fab-Intelligence/docs/images/);
the diagrams there are rendered directly from the Mermaid sources. To capture live screenshots,
run the stack (see the inner README) and add images to that folder — only real captures should be
committed.

## Project highlights

- Complete four-tier implementation, not a mock-up: real JWT flows, real database persistence, real
  trained ML models.
- **Verified**: backend integration/unit tests (13), AI service tests (10), a type-checked production
  frontend build, and a live **47-check** HTTP integration smoke test covering auth, RBAC, CRUD +
  DB persistence, AI proxy and telemetry ingest.
- Honest engineering: synthetic data labelled everywhere, AI output scoped and qualified, graceful
  degradation when the ML service is unavailable.

## Installation overview

```bash
cp .env.example .env          # inside Bio-Fab-Intelligence/, then edit secrets
docker compose up --build
```

- Frontend: <http://localhost:8088>
- API + Swagger UI: <http://localhost:8080/swagger-ui.html>
- AI health: <http://localhost:8000/ai/v1/health>

Detailed prerequisites, environment configuration, local development, testing and deployment steps
are in the [inner README](Bio-Fab-Intelligence/README.md) and
[`docs/INSTALLATION.md`](Bio-Fab-Intelligence/docs/INSTALLATION.md).

## Documentation

| Document | Description |
|----------|-------------|
| [Inner README](Bio-Fab-Intelligence/README.md) | Complete technical engineering documentation |
| [Architecture](Bio-Fab-Intelligence/docs/ARCHITECTURE.md) | System architecture and components |
| [System design](Bio-Fab-Intelligence/docs/SYSTEM_DESIGN.md) | Diagrams, components, sequence flows |
| [Data flow](Bio-Fab-Intelligence/docs/DATA_FLOW.md) | Data ingestion, processing and storage |
| [Installation](Bio-Fab-Intelligence/docs/INSTALLATION.md) | Prerequisites and setup |
| [API reference](Bio-Fab-Intelligence/docs/API_DOCUMENTATION.md) | REST endpoints and contracts |
| [Database design](Bio-Fab-Intelligence/docs/DATABASE_DESIGN.md) | Schema and TimescaleDB |
| [AI models](Bio-Fab-Intelligence/docs/AI_MODEL_DOCUMENTATION.md) | Models, features, limitations |
| [Security](Bio-Fab-Intelligence/docs/SECURITY.md) | Threat model and controls |
| [Testing](Bio-Fab-Intelligence/docs/TESTING.md) | Test strategy and commands |
| [Deployment](Bio-Fab-Intelligence/docs/DEPLOYMENT.md) | Container and host deployment |
| [Linux operations](Bio-Fab-Intelligence/docs/LINUX_OPERATIONS.md) | Edge and host operations |

## Author

**N J Bala Manikantan**

## License

Released under the [MIT License](./LICENSE). Copyright (c) 2026 N J Bala Manikantan.
