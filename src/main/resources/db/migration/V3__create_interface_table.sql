CREATE TABLE interface_def (
    id                    VARCHAR(255) PRIMARY KEY,
    name                  VARCHAR(255) NOT NULL,
    description           TEXT,
    parent_interface_id   VARCHAR(255) REFERENCES interface_def(id),
    required_property_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    ref_count             INTEGER NOT NULL DEFAULT 0,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_interface_def_parent ON interface_def(parent_interface_id);
CREATE INDEX idx_interface_def_ref_count ON interface_def(ref_count);
