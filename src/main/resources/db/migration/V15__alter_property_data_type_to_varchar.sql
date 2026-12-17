ALTER TABLE property
    ALTER COLUMN data_type TYPE VARCHAR(20)
    USING data_type::text;

ALTER TABLE property
    ADD CONSTRAINT chk_property_data_type
    CHECK (data_type IN ('STRING', 'INT', 'DATE', 'ENUM', 'ARRAY', 'STRUCT'));
