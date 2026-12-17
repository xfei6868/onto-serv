CREATE TABLE tenant (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    db_name     VARCHAR(100) NOT NULL UNIQUE,
    tier        VARCHAR(50) NOT NULL DEFAULT 'standard',
    status      VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_tenant_db_name ON tenant(db_name);
