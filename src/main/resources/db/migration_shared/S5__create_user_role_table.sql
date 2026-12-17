CREATE TABLE user_role (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES platform_user(id) ON DELETE CASCADE,
    role_id     BIGINT NOT NULL REFERENCES platform_role(id) ON DELETE CASCADE,
    tenant_id   BIGINT REFERENCES tenant(id) ON DELETE CASCADE,
    UNIQUE(user_id, role_id, tenant_id)
);
