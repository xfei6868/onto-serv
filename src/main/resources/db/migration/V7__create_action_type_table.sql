CREATE TABLE action_type (
    id              VARCHAR(255) PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    target_type     VARCHAR(20) NOT NULL CHECK (target_type IN ('OBJECT_TYPE', 'LINK_TYPE')),
    target_id       VARCHAR(255) NOT NULL,
    parameters      JSONB NOT NULL DEFAULT '[]'::jsonb,
    precondition    JSONB,
    effect          JSONB,
    required_roles  JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_action_type_target_type ON action_type(target_type);
CREATE INDEX idx_action_type_target_id ON action_type(target_id);
