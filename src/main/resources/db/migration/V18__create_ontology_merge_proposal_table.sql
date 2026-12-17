CREATE TABLE ontology_merge_proposal (
    id              BIGSERIAL PRIMARY KEY,
    ontology_id     VARCHAR(255) NOT NULL,
    source_branch_id VARCHAR(255) NOT NULL,
    target_branch_id VARCHAR(255) NOT NULL DEFAULT 'master',
    status          VARCHAR(32) NOT NULL,
    message         TEXT,
    checks          JSONB NOT NULL,
    draft_data      JSONB NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

ALTER TABLE ontology_merge_proposal
    ADD CONSTRAINT fk_ontology_merge_proposal_ontology
    FOREIGN KEY (ontology_id) REFERENCES ontology(id) ON DELETE CASCADE;

CREATE INDEX idx_ontology_merge_proposal_ontology ON ontology_merge_proposal(ontology_id);
CREATE INDEX idx_ontology_merge_proposal_branch ON ontology_merge_proposal(ontology_id, source_branch_id);
