# Bioprocess Workflow

This document describes the modelled upstream biomanufacturing workflow and how BioFab
Intelligence represents each stage. It mirrors how a real fed-batch upstream process is organised,
but **all data in the running demo is synthetic**.

## Stage map

```
Facility ─▶ Production Line ─▶ Bioreactor ─▶ Fermentation Run ─▶ Batch ─▶ Material Usage
                                                   │                  │
                                                   ├─ Process Params  ├─ Quality Measurements
                                                   ├─ Process Readings├─ Deviations
                                                   └─ Contamination   └─ Yield Prediction
```

## 1. Facilities
A **facility** is a physical site (`code`, `location`, `status`). It contains one or more
production lines. Managed from the **Facilities** page.

## 2. Production lines
A **production line** belongs to a facility and groups bioreactors with a capacity and status.
Managed from **Production Lines**.

## 3. Bioreactors
A **bioreactor** (vessel) runs on a production line. It has a capacity (L), a type (e.g. stirred-tank,
single-use), and a status. Sensors are attached to it. Managed from **Bioreactors** and **Sensors**.

## 4. Fermentation runs
A **run** executes on a bioreactor over a time window. It has a `run_code`, a status
(`PLANNED → RUNNING → COMPLETED / ABORTED`) and target process parameters. Operators:
- Create a run against a bioreactor.
- Transition status via `PATCH /fermentation/{id}/status?status=…`.

Each run accumulates:
- **Process parameters** — setpoints and acceptable min/max bands (temperature, pH, dissolved
  oxygen, agitation, etc.).
- **Process readings** — high-frequency time-series measurements (the TimescaleDB hypertable).
- **Contamination alerts** — if a bioreactor is flagged, operators acknowledge them.

Managed from **Fermentation** and **Process Parameters** / **Telemetry**.

## 5. Batches & traceability
A **production batch** is linked to a fermentation run and represents the lot produced. It carries
volume, status and a yield percentage. The batch is the unit of traceability:
- `GET /batches/{id}/traceability` returns the linked run, materials consumed, quality results and
  deviations — a forward/backward trace.
- Status transitions via `PATCH /batches/{id}/status?status=…`.
Managed from **Batches**.

## 6. Materials
**Raw materials** carry lot numbers, quantities, units, expiry and a reorder level. Consumption is
recorded against a batch (`POST /materials/usage`). The **low-stock** view (`/materials/low-stock`)
surfaces items at or below reorder level. Managed from **Materials**.

## 7. Quality
**Quality measurements** record a parameter result per batch with pass/fail status and a summary
(`/quality/summary`). This is where the AI quality-risk model can be consulted for a second
opinion (never a replacement for QC). Managed from **Quality**.

## 8. Deviations
A **deviation** captures an out-of-spec event for a batch with a severity and a lifecycle
(`OPEN → INVESTIGATING → RESOLVED`). Resolution records a corrective action. The AI can suggest
likely deviations from process points (`/ai/v1/deviations/detect` and `/api/v1/ai/deviations/detect`).
Managed from **Deviations**.

## 9. Equipment & maintenance
**Equipment** assets have a status; **maintenance** records schedule and completion. The equipment
model estimates failure risk to prioritise maintenance. Managed from **Equipment** and
**Maintenance**.

## 10. Analytics & AI touchpoints
- **Analytics**: production KPIs, trends, AI-health indicators and prediction summaries.
- **AI Insights**: yield estimate, fermentation forecast, quality analysis, equipment risk,
  deviation detection — each returning model version, feature attributions and a disclaimer.
- **Notifications**: operational alerts (deviations, low stock, contamination, maintenance) surface
  in the bell menu and Notifications page.
- **Infrastructure**: real host telemetry from the Linux monitor agent.

## Typical operator journey

1. Create/select a facility → line → bioreactor.
2. Plan a fermentation run and set target parameters and limits.
3. Start the run; telemetry (gateway/readings) flows in; monitor anomalies.
4. Record material usage and create the production batch.
5. Log quality measurements; raise/resolve any deviations.
6. Consult AI insights for yield/quality/failure risk (advisory only).
7. Complete the run and batch; review traceability and analytics.

> Everything above is a **process model**. No stage performs real biological or manufacturing
> control, and the system is not GMP-validated. See `docs/SECURITY.md`.
