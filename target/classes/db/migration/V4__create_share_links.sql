-- Flyway: create share_links table for public share links
CREATE TABLE IF NOT EXISTS share_links (
    id serial PRIMARY KEY,
    token text NOT NULL UNIQUE,
    tenant_id uuid NOT NULL,
    document_id uuid NOT NULL,
    expires_at timestamptz,
    max_downloads integer DEFAULT 1,
    downloads integer DEFAULT 0,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_share_links_token ON share_links(token);
