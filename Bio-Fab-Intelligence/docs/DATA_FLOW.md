# Data Flow

This document describes how data moves through BioFab Intelligence — from sources, through
validation, processing and analysis, into storage and out as user-facing output. All data is
synthetic/simulated.

## End-to-end data flow

```mermaid
flowchart LR
    subgraph Sources
        UI["User input<br/>(SPA forms)"]
        HOST["Host monitor<br/>(psutil)"]
        SENS["MQTT sensor topics"]
    end

    subgraph Ingestion
        APIIN["REST endpoints<br/>/api/v1/*"]
        AGENTIN["/infrastructure/ingest<br/>(X-Agent-Key)"]
        GW["MQTT gateway<br/>batch + spool"]
    end

    subgraph Validation
        VAL["Bean Validation<br/>payload & limits"]
    end

    subgraph Processing
        SVC["Service layer<br/>business rules"]
        AGG["Analytics aggregation"]
    end

    subgraph Analysis
        ML["FastAPI AI service<br/>predictions + SHAP"]
    end

    subgraph Storage
        PG[("PostgreSQL")]
        TS[("TimescaleDB<br/>process_readings")]
        CACHE[("Redis")]
    end

    subgraph Output
        RES["ApiResponse envelope"]
        DASH["Dashboards / charts"]
    end

    UI --> APIIN
    HOST --> AGENTIN
    SENS --> GW --> APIIN
    APIIN --> VAL
    AGENTIN --> VAL
    VAL --> SVC
    SVC --> PG
    SVC --> TS
    SVC --> CACHE
    SVC --> AGG
    SVC -->|proxy| ML
    ML --> RES
    AGG --> RES
    PG --> RES
    TS --> RES
    RES --> DASH
```

**Source:** [`images/data-flow.mmd`](images/data-flow.mmd)

## Stages

1. **Sources** — user form submissions, host metrics from the Linux monitor, and sensor readings
   published on MQTT topics and bridged by the edge gateway.
2. **Ingestion** — authenticated REST endpoints (JWT) for user actions; agent-key protected ingest
   for telemetry; the MQTT gateway batches readings and spools to disk while offline.
3. **Validation** — Jakarta Bean Validation on request DTOs; domain-level checks (e.g. limits for
   quality evaluation).
4. **Processing** — service-layer business logic: traceability updates, quality pass/fail, status
   transitions, audit logging.
5. **Analysis** — the backend proxies prediction requests to the FastAPI AI service, which returns
   predictions with feature attributions and a disclaimer.
6. **Storage** — relational entities in PostgreSQL; high-volume readings in a TimescaleDB
   hypertable; optional Redis caching.
7. **Output** — responses wrapped in the uniform `ApiResponse<T>` envelope and rendered by the SPA
   dashboards and tables.

## AI prediction data flow

```mermaid
flowchart LR
    REQ["Prediction request<br/>(features)"]
    PROXY["Backend AiClientService"]
    FAST["FastAPI /ai/v1/*"]
    REG["ModelRegistry<br/>(trained on startup)"]
    PRED["Prediction + attributions"]
    DISC["Disclaimer + model version"]
    RES["Response to client"]

    REQ --> PROXY --> FAST --> REG
    REG --> PRED --> RES
    REG --> DISC --> RES
```

**Source:** [`images/ai-workflow.mmd`](images/ai-workflow.mmd)

If the AI service is unreachable, the backend degrades gracefully and reports that prediction is
unavailable rather than fabricating a result.
