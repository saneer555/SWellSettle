-- Flyway: create email_inboxes and email_ingestion_log tables
CREATE TABLE IF NOT EXISTS email_inboxes (
    id serial PRIMARY KEY,
    tenant_id uuid NOT NULL,
    name text NOT NULL,
    host text NOT NULL,
    port integer NOT NULL DEFAULT 993,
    username text,
    folder text NOT NULL DEFAULT 'INBOX',
    use_ssl boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    last_checked timestamptz,
    is_active boolean NOT NULL DEFAULT true
);

CREATE TABLE IF NOT EXISTS email_ingestion_log (
    id serial PRIMARY KEY,
    message_id text NOT NULL,
    tenant_id uuid NOT NULL,
    document_id uuid,
    subject text,
    from_address text,
    received_at timestamptz,
    processed_at timestamptz,
    status text,
    raw_headers text,
    raw_body text
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_email_ingestion_message_id ON email_ingestion_log(message_id);
