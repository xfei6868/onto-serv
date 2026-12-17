-- Backfill: create a default ontology and assign all existing rows to it.
-- This runs after V10 (add columns) and before V11 (add NOT NULL + FK constraints).

INSERT INTO ontology (id, name, description)
VALUES ('default', 'Default Ontology', 'Auto-created for data migration')
ON CONFLICT (id) DO NOTHING;

UPDATE property SET ontology_id = 'default' WHERE ontology_id IS NULL;
UPDATE interface_def SET ontology_id = 'default' WHERE ontology_id IS NULL;
UPDATE object_type SET ontology_id = 'default' WHERE ontology_id IS NULL;
UPDATE link_type SET ontology_id = 'default' WHERE ontology_id IS NULL;
UPDATE action_type SET ontology_id = 'default' WHERE ontology_id IS NULL;
UPDATE ontology_snapshot SET ontology_id = 'default' WHERE ontology_id IS NULL;
