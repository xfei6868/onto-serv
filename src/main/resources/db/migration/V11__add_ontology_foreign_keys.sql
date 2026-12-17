ALTER TABLE property
    ADD CONSTRAINT fk_property_ontology FOREIGN KEY (ontology_id) REFERENCES ontology(id),
    ALTER COLUMN ontology_id SET NOT NULL;

ALTER TABLE interface_def
    ADD CONSTRAINT fk_interface_ontology FOREIGN KEY (ontology_id) REFERENCES ontology(id),
    ALTER COLUMN ontology_id SET NOT NULL;

ALTER TABLE object_type
    ADD CONSTRAINT fk_object_type_ontology FOREIGN KEY (ontology_id) REFERENCES ontology(id),
    ALTER COLUMN ontology_id SET NOT NULL;

ALTER TABLE link_type
    ADD CONSTRAINT fk_link_type_ontology FOREIGN KEY (ontology_id) REFERENCES ontology(id),
    ALTER COLUMN ontology_id SET NOT NULL;

ALTER TABLE action_type
    ADD CONSTRAINT fk_action_type_ontology FOREIGN KEY (ontology_id) REFERENCES ontology(id),
    ALTER COLUMN ontology_id SET NOT NULL;

ALTER TABLE ontology_snapshot
    ADD CONSTRAINT fk_snapshot_ontology FOREIGN KEY (ontology_id) REFERENCES ontology(id),
    ALTER COLUMN ontology_id SET NOT NULL;

CREATE INDEX idx_property_ontology ON property(ontology_id);
CREATE INDEX idx_interface_ontology ON interface_def(ontology_id);
CREATE INDEX idx_object_type_ontology ON object_type(ontology_id);
CREATE INDEX idx_link_type_ontology ON link_type(ontology_id);
CREATE INDEX idx_action_type_ontology ON action_type(ontology_id);
CREATE INDEX idx_snapshot_ontology ON ontology_snapshot(ontology_id);
