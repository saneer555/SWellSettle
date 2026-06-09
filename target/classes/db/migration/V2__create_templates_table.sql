-- Flyway migration: create templates table and seed invoice_standard_v1
CREATE TABLE IF NOT EXISTS templates (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid,
    name text NOT NULL,
    version text NOT NULL,
    jrxml text NOT NULL,
    is_global boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now()
);

INSERT INTO templates (id, tenant_id, name, version, jrxml, is_global)
SELECT gen_random_uuid(), NULL, 'invoice_standard_v1', '1', '\n<jasper/>' , true
WHERE NOT EXISTS (SELECT 1 FROM templates WHERE name='invoice_standard_v1');
-- Flyway: create templates table and seed a default template entry
CREATE TABLE IF NOT EXISTS templates (
    id serial PRIMARY KEY,
    name text NOT NULL,
    lane text,
    carrier text,
    document_type text,
    jrxml_path text NOT NULL,
    is_default boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz
);

INSERT INTO templates (name, lane, carrier, document_type, jrxml_path, is_default)
VALUES ('invoice_standard_v1', NULL, NULL, 'INVOICE', 'templates/jasper/invoice_standard_v1.jrxml', true)
ON CONFLICT DO NOTHING;
