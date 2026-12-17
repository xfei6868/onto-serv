CREATE TABLE object_type (
    id                VARCHAR(255) PRIMARY KEY,
    display_name      VARCHAR(255) NOT NULL,
    description       TEXT,
    icon              VARCHAR(100),
    property_bindings JSONB NOT NULL DEFAULT '[]'::jsonb,
    primary_key       VARCHAR(255),
    namespace         VARCHAR(100),
    tags              JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_object_type_namespace ON object_type(namespace);
CREATE INDEX idx_object_type_tags ON object_type USING GIN (tags);
