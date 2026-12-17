CREATE TABLE user_tenant (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES platform_user(id) ON DELETE CASCADE,
    tenant_id   BIGINT NOT NULL REFERENCES tenant(id) ON DELETE CASCADE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    UNIQUE(user_id, tenant_id)
);

CREATE INDEX idx_user_tenant_user ON user_tenant(user_id);
CREATE INDEX idx_user_tenant_tenant ON user_tenant(tenant_id);
