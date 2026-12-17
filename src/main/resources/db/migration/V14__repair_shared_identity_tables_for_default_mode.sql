ALTER TABLE tenant
    ADD COLUMN IF NOT EXISTS tier VARCHAR(50) NOT NULL DEFAULT 'standard';

ALTER TABLE platform_user
    ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255),
    ADD COLUMN IF NOT EXISTS enabled BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE platform_user
SET password_hash = COALESCE(password_hash, password, '')
WHERE password_hash IS NULL;

ALTER TABLE platform_user
    ALTER COLUMN password_hash SET NOT NULL;

ALTER TABLE user_tenant
    ADD COLUMN IF NOT EXISTS id BIGSERIAL,
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW();

ALTER TABLE user_role
    ADD COLUMN IF NOT EXISTS id BIGSERIAL,
    ADD COLUMN IF NOT EXISTS tenant_id BIGINT REFERENCES tenant(id) ON DELETE CASCADE;

CREATE UNIQUE INDEX IF NOT EXISTS idx_tenant_db_name ON tenant(db_name);
CREATE INDEX IF NOT EXISTS idx_user_tenant_user ON user_tenant(user_id);
CREATE INDEX IF NOT EXISTS idx_user_tenant_tenant ON user_tenant(tenant_id);
