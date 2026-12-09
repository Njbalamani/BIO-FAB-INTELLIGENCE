-- Enable TimescaleDB in the database. Table creation is handled by the
-- application (Hibernate) on first start; the hypertable conversion and
-- retention policies in V2__timescale_hypertable.sql can then be applied.
CREATE EXTENSION IF NOT EXISTS timescaledb;
