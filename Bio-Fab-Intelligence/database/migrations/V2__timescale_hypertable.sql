-- =====================================================================
-- BioFab Intelligence - TimescaleDB time-series setup
-- Migration V2: hypertable, retention and continuous aggregates
-- Requires the TimescaleDB extension (timescale/timescaledb Docker image).
-- =====================================================================

CREATE EXTENSION IF NOT EXISTS timescaledb;

-- Promote process_readings to a hypertable partitioned by recorded_at.
SELECT create_hypertable(
    'process_readings',
    'recorded_at',
    if_not_exists => TRUE,
    migrate_data => TRUE
);

-- Compression for older data (TimescaleDB 2.x).
ALTER TABLE process_readings SET (
    timescaledb.compress,
    timescaledb.compress_segmentby = 'bioreactor_id, parameter_type',
    timescaledb.compress_orderby = 'recorded_at DESC'
);

SELECT add_compression_policy('process_readings', INTERVAL '7 days', if_not_exists => TRUE);

-- Retain raw readings for 90 days.
SELECT add_retention_policy('process_readings', INTERVAL '90 days', if_not_exists => TRUE);

-- Continuous aggregate: hourly averages per bioreactor + parameter.
CREATE MATERIALIZED VIEW IF NOT EXISTS process_readings_hourly
WITH (timescaledb.continuous) AS
SELECT
    time_bucket('1 hour', recorded_at) AS bucket,
    bioreactor_id,
    parameter_type,
    avg(reading_value)  AS avg_value,
    min(reading_value)  AS min_value,
    max(reading_value)  AS max_value,
    count(*)            AS sample_count
FROM process_readings
GROUP BY bucket, bioreactor_id, parameter_type
WITH NO DATA;

SELECT add_continuous_aggregate_policy('process_readings_hourly',
    start_offset => INTERVAL '3 days',
    end_offset   => INTERVAL '1 hour',
    schedule_interval => INTERVAL '1 hour',
    if_not_exists => TRUE);
