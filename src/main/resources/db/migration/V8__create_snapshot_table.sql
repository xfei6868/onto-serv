CREATE TABLE ontology_snapshot (
    id              SERIAL PRIMARY KEY,
    version_label   VARCHAR(100) NOT NULL,
    description     TEXT,
    data            JSONB NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_snapshot_created_at ON ontology_snapshot(created_at DESC);
