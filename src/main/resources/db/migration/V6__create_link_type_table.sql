CREATE TABLE link_type (
    id                      VARCHAR(255) PRIMARY KEY,
    name                    VARCHAR(255) NOT NULL,
    source_object_type_id   VARCHAR(255) NOT NULL REFERENCES object_type(id),
    target_object_type_id   VARCHAR(255) NOT NULL REFERENCES object_type(id),
    cardinality             VARCHAR(20) NOT NULL DEFAULT 'ONE_TO_MANY',
    reverse_name            VARCHAR(255),
    bidirectional           BOOLEAN NOT NULL DEFAULT TRUE,
    semantic                VARCHAR(20) NOT NULL DEFAULT 'NONE',
    property_bindings       JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_link_type_source ON link_type(source_object_type_id);
CREATE INDEX idx_link_type_target ON link_type(target_object_type_id);
CREATE UNIQUE INDEX idx_link_type_source_target_reverse ON link_type(source_object_type_id, target_object_type_id, reverse_name) WHERE reverse_name IS NOT NULL;
