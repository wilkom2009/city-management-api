CREATE TABLE municipalities (
    id UUID PRIMARY KEY,
    code VARCHAR(6) NOT NULL,
    name VARCHAR(150) NOT NULL,
    CONSTRAINT uk_municipalities_code UNIQUE (code),
    CONSTRAINT ck_municipalities_code_format CHECK (code ~ '^[A-Z0-9]{6}$'),
    CONSTRAINT ck_municipalities_code_normalized CHECK (code = upper(code)),
    CONSTRAINT ck_municipalities_name_length CHECK (char_length(name) BETWEEN 2 AND 150)
);
