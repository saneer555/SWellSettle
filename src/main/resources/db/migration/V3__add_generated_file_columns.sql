-- Flyway migration: add generated file columns to document_processing_state
ALTER TABLE document_processing_state
    ADD COLUMN IF NOT EXISTS generated_file_path text,
    ADD COLUMN IF NOT EXISTS generated_at timestamptz;
-- Flyway: add generated file path and timestamp to document_processing_state
ALTER TABLE document_processing_state
    ADD COLUMN IF NOT EXISTS generated_file_path text,
    ADD COLUMN IF NOT EXISTS generated_at timestamptz;
