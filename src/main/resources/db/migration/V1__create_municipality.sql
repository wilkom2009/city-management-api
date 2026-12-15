create table municipality (
    id uuid primary key,
    code varchar(10) not null,
    name varchar(150) not null,
    constraint municipality_code_format
        check (code ~ '^[A-Z0-9]{6,10}$'),
    constraint municipality_code_unique unique (code),
    constraint municipality_name_length
        check (char_length(btrim(name)) between 2 and 150)
);
