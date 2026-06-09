-- Flyway migration: create document_processing_state table
CREATE TABLE IF NOT EXISTS document_processing_state (
    tenant_id UUID NOT NULL,
    document_id UUID PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    processing_step text NOT NULL,
    extracted_data jsonb,
    confidence_score double precision,
    attempts integer NOT NULL DEFAULT 0,
    last_error text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz
);

ALTER TABLE document_processing_state
    ADD CONSTRAINT processing_step_check CHECK (processing_step IN (
        'UPLOAD_RECEIVED','OCR','CLASSIFICATION','EXTRACTION','TEMPLATE_MATCH','PDF_GENERATION','REVIEW','COMPLETED','FAILED'
    ));

CREATE INDEX IF NOT EXISTS idx_dps_tenant ON document_processing_state(tenant_id);
