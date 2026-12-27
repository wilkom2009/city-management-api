create table municipality_deletion_audit (
    id uuid primary key default gen_random_uuid(),
    municipality_id uuid not null,
    municipality_code varchar(10) not null,
    municipality_name varchar(150) not null,
    administrator_issuer text not null,
    administrator_subject text not null,
    deletion_reason varchar(32) not null,
    deleted_at timestamp with time zone not null,
    constraint municipality_deletion_audit_code_format
        check (municipality_code ~ '^[A-Z0-9]{6,10}$'),
    constraint municipality_deletion_audit_name_length
        check (char_length(btrim(municipality_name)) between 2 and 150),
    constraint municipality_deletion_audit_issuer_not_blank
        check (char_length(btrim(administrator_issuer)) > 0),
    constraint municipality_deletion_audit_subject_not_blank
        check (char_length(btrim(administrator_subject)) > 0),
    constraint municipality_deletion_audit_reason
        check (deletion_reason = 'REGISTERED_BY_MISTAKE')
);

create index municipality_deletion_audit_municipality_id_idx
    on municipality_deletion_audit (municipality_id);

create index municipality_deletion_audit_code_idx
    on municipality_deletion_audit (municipality_code);

create function reject_municipality_deletion_audit_mutation()
returns trigger
language plpgsql
as $$
begin
    raise exception 'municipality deletion audit rows are append-only';
end;
$$;

create trigger municipality_deletion_audit_append_only_update
before update on municipality_deletion_audit
for each row
execute function reject_municipality_deletion_audit_mutation();

create trigger municipality_deletion_audit_append_only_delete
before delete on municipality_deletion_audit
for each row
execute function reject_municipality_deletion_audit_mutation();
