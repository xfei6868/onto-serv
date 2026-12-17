CREATE TYPE data_type_enum AS ENUM ('STRING', 'INT', 'DATE', 'ENUM', 'ARRAY', 'STRUCT');

CREATE TABLE property (
    id               VARCHAR(255) PRIMARY KEY,
    name             VARCHAR(255) NOT NULL,
    data_type        data_type_enum NOT NULL,
    validation_rules JSONB DEFAULT '{}'::jsonb,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_property_data_type ON property (data_type);
