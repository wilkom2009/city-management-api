ALTER TABLE municipalities
    ALTER COLUMN code TYPE VARCHAR(10);

ALTER TABLE municipalities
    DROP CONSTRAINT ck_municipalities_code_format;

ALTER TABLE municipalities
    ADD CONSTRAINT ck_municipalities_code_format
    CHECK (code ~ '^[A-Z0-9]{6,10}$');
