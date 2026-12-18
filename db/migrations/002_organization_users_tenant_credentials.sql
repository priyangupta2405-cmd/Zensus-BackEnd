-- Per-membership Azure / tenant integration credentials (nullable).

ALTER TABLE organization_users
    ADD COLUMN IF NOT EXISTS tenant_id VARCHAR(255) DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS client_id VARCHAR(255) DEFAULT NULL,
    ADD COLUMN IF NOT EXISTS client_secret TEXT DEFAULT NULL;