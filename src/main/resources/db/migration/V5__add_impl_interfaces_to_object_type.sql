ALTER TABLE object_type ADD COLUMN IF NOT EXISTS implemented_interface_ids JSONB NOT NULL DEFAULT '[]'::jsonb;
