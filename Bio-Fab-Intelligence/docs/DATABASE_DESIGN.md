# Database Design

Relational model for the bioprocess domain, with a TimescaleDB hypertable for time-series
readings. The canonical DDL is `database/migrations/V1__init_schema.sql`; the ER diagram is
`database/diagrams/er_diagram.mermaid`.

## Entity overview

```
users ──< user_roles >── roles
facilities ──< production_lines ──< bioreactors ──< process_sensors
                                          │
                                          └──< fermentation_runs ──< production_batches
                                                     │                    │
                                                     ├──< process_readings├──< material_usages >── raw_materials
                                                     ├──< process_parameters
                                                     ├──< quality_measurements
                                                     └──< process_deviations
bioreactors ──< contamination_alerts
equipment ──< equipment_maintenance
production_batches ──< yield_predictions
production_batches ──< production_metrics
notifications, audit_logs  (standalone operational tables)
```

## Tables

### Identity & access
| Table | Purpose | Key columns |
|-------|---------|-------------|
| `roles` | Role catalogue | `name` (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_OPERATOR`, `ROLE_ANALYST`, `ROLE_VIEWER`) |
| `users` | Accounts | `username` (unique), `email` (unique), `password_hash`, `enabled`, profile fields |
| `user_roles` | Many-to-many link | `user_id`, `role_id` |

### Physical hierarchy
| Table | Purpose | Key columns |
|-------|---------|-------------|
| `facilities` | Sites | `name`, `code`, `location`, `status` |
| `production_lines` | Lines within a facility | `facility_id`, `name`, `status`, `capacity` |
| `bioreactors` | Vessels on a line | `production_line_id`, `name`, `capacity_liters`, `type`, `status` |
| `process_sensors` | Sensors attached to a bioreactor | `bioreactor_id`, `sensor_type`, `unit`, `status` |

### Process execution
| Table | Purpose | Key columns |
|-------|---------|-------------|
| `fermentation_runs` | A run on a bioreactor | `bioreactor_id`, `run_code`, `status`, start/end times, target params |
| `production_batches` | Batch linked to a run | `fermentation_run_id`, `batch_code`, `status`, `volume`, `yield_percent` |
| `process_readings` | **Time-series** sensor readings | `bioreactor_id`, `sensor_type`, `reading_value`, `unit`, `recorded_at` |
| `process_parameters` | Setpoints/limits per run | `fermentation_run_id`, `parameter`, `value`, `unit`, min/max |

> `process_readings.value` is mapped to the column **`reading_value`** and reads are indexed on
> `(bioreactor_id, recorded_at)` for fast range queries.

### Materials & quality
| Table | Purpose | Key columns |
|-------|---------|-------------|
| `raw_materials` | Inventory | `name`, `lot_number`, `quantity`, `reorder_level`, `unit`, `expiry_date` |
| `material_usages` | Consumption per batch | `batch_id`, `material_id`, `quantity`, `used_at` |
| `quality_measurements` | QC results | `batch_id`, `parameter`, `value`, `unit`, `status`, `measured_at` |
| `process_deviations` | Exceptions | `batch_id`, `severity`, `status`, `description`, `corrective_action` |
| `contamination_alerts` | Contamination events | `bioreactor_id`, `severity`, `acknowledged`, `detected_at` |

### Equipment & assets
| Table | Purpose | Key columns |
|-------|---------|-------------|
| `equipment` | Assets | `name`, `type`, `location`, `status`, `last_maintenance` |
| `equipment_maintenance` | Maintenance records | `equipment_id`, `type`, `status`, `scheduled_date`, `completed_date` |

### Analytics & operations
| Table | Purpose | Key columns |
|-------|---------|-------------|
| `yield_predictions` | Stored model outputs | `batch_id`, `predicted_yield`, `confidence`, `model_version` |
| `production_metrics` | Aggregated KPIs | `metric_date`, `facility_id`, `metric_name`, `value` |
| `notifications` | User notifications | `user_id`, `title`, `message`, `severity`, `read` |
| `audit_logs` | Security/audit trail | `username`, `action`, `resource`, `event_time` (column for `timestamp`) |

## Time-series strategy

`process_readings` is high-volume. `V2__timescale_hypertable.sql`:

- Enables the `timescaledb` extension.
- Converts `process_readings` into a hypertable partitioned on `recorded_at`.
- Adds a compression policy (older chunks) and a retention policy (drop very old chunks), both
  configurable.

This keeps recent data fast while bounding storage. In a plain PostgreSQL deployment the same table
works without Timescale; the conversion is optional.

## Conventions

- **Timestamps** are stored in UTC; Hibernate `jdbc.time_zone=UTC`.
- **Enums** are stored as strings for readability and stable migrations.
- **Soft references** use foreign keys with explicit `ON DELETE` behaviour (restrict/cascade as
  appropriate to preserve traceability).
- **Unique codes** (`run_code`, `batch_code`, `lot_number`) support human-facing traceability and
  are indexed.
- **Auditing** is centralised in `audit_logs`; security-relevant actions are recorded there.
- Hibernate `ddl-auto=update` (prod) evolves the schema; the SQL migrations remain the reviewable
  source of truth for a managed migration tool.
