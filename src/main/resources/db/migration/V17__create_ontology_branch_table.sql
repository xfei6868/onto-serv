CREATE TABLE ontology_branch (
    id              VARCHAR(255) NOT NULL,
    ontology_id     VARCHAR(255) NOT NULL,
    display_name    VARCHAR(255) NOT NULL,
    description     TEXT,
    base_branch_id  VARCHAR(255),
    draft_data      JSONB NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    PRIMARY KEY (ontology_id, id)
);

ALTER TABLE ontology_branch
    ADD CONSTRAINT fk_ontology_branch_ontology
    FOREIGN KEY (ontology_id) REFERENCES ontology(id) ON DELETE CASCADE;

CREATE INDEX idx_ontology_branch_ontology_id ON ontology_branch(ontology_id);
