-- Flyway: create analytics_records table for nightly aggregates
CREATE TABLE IF NOT EXISTS analytics_records (
    id serial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    metric_date date NOT NULL,
    processed_count integer NOT NULL DEFAULT 0,
    review_count integer NOT NULL DEFAULT 0,
    failed_count integer NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_analytics_tenant_date ON analytics_records(tenant_id, metric_date);
