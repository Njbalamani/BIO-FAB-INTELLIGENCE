# System Design

This document presents the system design of BioFab Intelligence through diagrams derived from the
actual source code. Mermaid sources are stored in [`images/`](images/).

- [Component architecture](#component-architecture)
- [Use case](#use-case)
- [Request sequence](#request-sequence)
- [Module interaction](#module-interaction)
- [Entity relationship](#entity-relationship)
- [Deployment architecture](#deployment-architecture)

---

## Component architecture

```mermaid
flowchart TB
    subgraph Presentation["Presentation tier"]
        SPA["React SPA<br/>TypeScript · Vite · Tailwind · Recharts"]
    end

    subgraph Edge["Edge & operations tier"]
        GW["MQTT edge gateway<br/>(Python)"]
        MON["Host monitor<br/>(Python · psutil)"]
        MQ[("Mosquitto<br/>MQTT broker")]
    end

    subgraph Application["Application tier"]
        NG["Nginx<br/>serves SPA · proxies /api"]
        API["Spring Boot API<br/>security · domain · audit · AI proxy"]
    end

    subgraph Intelligence["Intelligence tier"]
        AI["FastAPI ML service<br/>/ai/v1 · models trained on startup"]
    end

    subgraph Data["Data tier"]
        DB[("PostgreSQL / TimescaleDB")]
        RC[("Redis cache")]
    end

    SPA -->|HTTPS · JWT| NG
    NG -->|/api| API
    API -->|JPA| DB
    API -->|cache| RC
    API -->|HTTP /ai/v1| AI
    GW --> MQ
    GW -->|sensor readings| API
    MON -->|POST /infrastructure/ingest| API
    AI -.->|joblib artifacts| ART["Model artifacts"]
```

**Source:** [`images/architecture.mmd`](images/architecture.mmd)

## Use case

```mermaid
flowchart LR
    Viewer([Viewer])
    Analyst([Analyst])
    Operator([Operator])
    Manager([Manager])
    Admin([Admin])

    Viewer --> R1[Browse dashboards & data]
    Analyst --> R1
    Analyst --> R2[View analytics & AI insights]
    Operator --> R3[Record runs, readings & quality]
    Manager --> R3
    Manager --> R4[Manage lines, equipment, maintenance]
    Manager --> R5[Review deviations & contamination]
    Admin --> R6[Manage users & roles]
    Admin --> R7[Review audit logs]
    All([All roles]) --> R8[Sign in / refresh token]
    Agent([Telemetry agent]) --> R9[Post host metrics via agent key]
```

**Source:** [`images/use-case.mmd`](images/use-case.mmd)

## Request sequence

Example: an authenticated user loads the dashboard.

```mermaid
sequenceDiagram
    actor U as User
    participant SPA as React SPA
    participant NG as Nginx
    participant API as Spring Boot API
    participant SEC as JwtAuthenticationFilter
    participant SVC as AnalyticsService
    participant DB as PostgreSQL

    U->>SPA: Open dashboard
    SPA->>NG: GET /api/v1/analytics/overview (Bearer JWT)
    NG->>API: proxy /api
    API->>SEC: validate token
    SEC-->>API: authenticated principal
    API->>SVC: aggregate KPIs
    SVC->>DB: queries
    DB-->>SVC: rows
    SVC-->>API: DTO
    API-->>NG: ApiResponse{data}
    NG-->>SPA: JSON
    SPA-->>U: Render charts & cards
```

**Source:** [`images/sequence.mmd`](images/sequence.mmd)

## Module interaction

```mermaid
flowchart TB
    SPA[React SPA] -->|REST| API[Spring Boot API]
    API --> AUTH[Auth & Security]
    API --> DOMAIN[Domain controllers]
    API --> ANALYTICS[Analytics service]
    API --> AIPROXY[AI proxy service]
    API --> INFRA[Infrastructure]
    AUTH --> USER[User / Role repos]
    DOMAIN --> REPOS[Module repositories]
    ANALYTICS --> REPOS
    INFRA --> NODEREPO[Node metric repo]
    REPOS --> DB[(PostgreSQL)]
    USER --> DB
    NODEREPO --> DB
    AIPROXY --> MLSVC[FastAPI AI service]
```

**Source:** [`images/module-interaction.mmd`](images/module-interaction.mmd)

## Entity relationship

```mermaid
erDiagram
    FACILITY ||--o{ PRODUCTION_LINE : hosts
    PRODUCTION_LINE ||--o{ BIOREACTOR : contains
    BIOREACTOR ||--o{ PROCESS_SENSOR : monitors
    BIOREACTOR ||--o{ FERMENTATION_RUN : runs
    FERMENTATION_RUN ||--o{ PROCESS_READING : produces
    FERMENTATION_RUN ||--o{ PROCESS_PARAMETER : defines
    FERMENTATION_RUN ||--o| PRODUCTION_BATCH : yields
    PRODUCTION_BATCH ||--o{ QUALITY_MEASUREMENT : evaluated_by
    PRODUCTION_LINE ||--o{ PRODUCTION_BATCH : schedules
    BIOREACTOR ||--o{ PROCESS_DEVIATION : raises
    FERMENTATION_RUN ||--o{ PROCESS_DEVIATION : raises
    BIOREACTOR ||--o{ CONTAMINATION_ALERT : raises
    RAW_MATERIAL ||--o{ MATERIAL_USAGE : used_in
    PRODUCTION_BATCH ||--o{ MATERIAL_USAGE : consumes
    FACILITY ||--o{ EQUIPMENT : owns
    EQUIPMENT ||--o{ EQUIPMENT_MAINTENANCE : scheduled_for
    FACILITY ||--o{ PRODUCTION_METRIC : reports
    USER }o--o{ ROLE : assigned
    USER ||--o{ NOTIFICATION : receives
```

The canonical diagram also lives at
[`../database/diagrams/er_diagram.mermaid`](../database/diagrams/er_diagram.mermaid).

## Deployment architecture

```mermaid
flowchart TB
    subgraph Host["Host / server"]
        subgraph Compose["Docker Compose network"]
            FE["frontend<br/>Nginx :8088→80"]
            BE["backend<br/>Spring Boot :8080"]
            AIS["ai-service<br/>FastAPI :8000"]
            PG[("timescaledb<br/>PostgreSQL :5432")]
            RD[("redis :6379")]
            MB[("mqtt :1883")]
        end
        AGENT["host monitor / gateway<br/>(systemd)"]
    end
    Internet([Clients]) --> FE
    FE --> BE
    BE --> PG
    BE --> RD
    BE --> AIS
    MB --- AGENT
    AGENT --> BE
```

**Source:** [`images/deployment-architecture.mmd`](images/deployment-architecture.mmd)
