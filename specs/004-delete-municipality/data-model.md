# Phase 1 Data Model: Delete Municipality

## Scope

This design adds a `Long` optimistic version column to Municipality, an
independent audit table, and transient application/domain types for deletion
orchestration.

## Existing Municipality

| Attribute | Type | Rules |
|---|---|---|
| id | UUID | Immutable internal identifier; primary key |
| code | String (6-10) | Normalized uppercase, existing unique constraint, external deletion lookup key |
| name | String (2-150) | Existing validated municipality name |
| version | Long | JPA `@Version`; initialized for existing rows and incremented by every representation-changing write |

### State transitions

```text
REGISTERED -- valid If-Match + UNREFERENCED + successful audit --> PHYSICALLY DELETED
PHYSICALLY DELETED -- code registration permitted after commit --> NEW REGISTERED row with new UUID
```

There is no retained/deleted flag, restoration state, or soft-delete state.

## Transient deletion request

`MunicipalityDeletionCommand` (application record):

| Field | Type | Validation |
|---|---|---|
| normalizedCode | String | Existing Municipality code rules |
| deletionReason | enum/code | Exactly `REGISTERED_BY_MISTAKE` |
| suppliedIfMatch | String or absent | Presence is evaluated after municipality existence; blank is present but syntactically invalid |
| administratorIssuer | String | Non-null and non-blank; sourced from validated JWT `iss` |
| administratorSubject | String | Non-null and non-blank; sourced from validated JWT `sub` |

The command must not contain a client-supplied actor identifier, UUID deletion
target, free text, or DELETE body.

## Verified administrator actor

`MunicipalityDeletionActor` (application value, or equivalent validated
component):

| Field | Source | Rule |
|---|---|---|
| issuer | `Jwt.getIssuer()` | Validated configured issuer; blank rejected for this operation |
| subject | `Jwt.getSubject()` | Non-blank for this operation |

Role authorization is evaluated after actor identity. Both values are copied
into the deletion audit record.

## Dependency verification

Feature-owned port result:

```text
UNREFERENCED -> deletion may continue
REFERENCED   -> HTTP 409 MUNICIPALITY_IN_USE
UNAVAILABLE  -> HTTP 503 DEPENDENCY_CHECK_UNAVAILABLE
```

The result is derived from the normalized business code. The approved simulator
has no persistent entity, is explicitly enabled only in local/test
environments, and defaults to `UNREFERENCED` only while enabled. If no verifier
is available or verification fails, deletion returns 503.

## Municipality deletion event

`MunicipalityDeletedEvent` (domain event, immutable):

| Field | Type | Source |
|---|---|---|
| municipalityId | UUID | Pre-delete managed entity |
| municipalityCode | String | Pre-delete normalized code |
| municipalityName | String | Pre-delete name |
| administratorIssuer | String | Validated JWT |
| administratorSubject | String | Validated JWT |
| deletionReason | enum/code | Validated header |
| deletionTimestamp | Instant (UTC) | Injected `Clock` at transaction time |

The event is published before commit and consumed synchronously in the Audit
feature. It must not reference a managed `MunicipalityEntity`.

## Municipality deletion audit record

Recommended table: `municipality_deletion_audit`

| Column | Type | Constraints / purpose |
|---|---|---|
| id | uuid | Primary key; server-generated |
| municipality_id | uuid | Required independent snapshot; no foreign key |
| municipality_code | varchar(10) | Required; normalized code snapshot |
| municipality_name | varchar(150) | Required; pre-delete name snapshot |
| administrator_issuer | text | Required and non-blank |
| administrator_subject | text | Required and non-blank |
| deletion_reason | varchar(32) | Required; check equals `REGISTERED_BY_MISTAKE` |
| deleted_at | timestamptz | Required; persisted UTC instant |

Recommended indexes:

- `municipality_deletion_audit_municipality_id_idx` on `municipality_id`.
- `municipality_deletion_audit_code_idx` on `municipality_code`.

Recommended append-only controls:

- No application repository exposes update/delete operations.
- Database trigger rejects `UPDATE` and `DELETE` on
  audit rows.
- Changes to retention behavior require a separately approved Flyway migration
  and may not be part of this feature.

## Migration plan

`V2__add_municipality_version.sql`:

1. Adds a non-null `version bigint` column with an initial value for existing
   rows.
2. Is forward-applicable and does not change business values.

`V3__create_municipality_deletion_audit.sql`:

1. Creates the audit table and indexes additively.
2. Adds length/non-blank/reason constraints.
3. Adds append-only protection.
4. Makes no further changes to the `municipality` table.
5. Requires no audit data backfill.

The migrations are APPROVED. The overall technical implementation plan,
including Flyway V3 database constraints and trigger-based rejection of
`UPDATE` and `DELETE`, was approved by Wilson Koffi KOMLAN on 2026-12-26.

## ETag representation model

The opaque strong validator is derived deterministically from:

```text
immutable municipality UUID + persisted Long @Version
```

Invariant:

```text
GET-by-UUID(body) == GET-by-code(body)
GET-by-UUID(ETag) == GET-by-code(ETag)
```

No business attribute is hashed. This is a public validator, not authentication
material. Every representation-changing write increments the version. The
existing response schema remains unchanged.

## Transaction and concurrency invariants

1. Municipality lookup, dependency outcome, ETag comparison, physical managed
   delete, event publication, and audit flush use one transaction.
2. Audit persistence must not use a foreign key to the municipality.
3. JPA optimistic locking permits at most one concurrent delete or stale
   representation update to commit for a municipality/version.
4. Audit insertion failure rolls back physical deletion.
5. A stale ETag for a deleted municipality cannot match a later row that reused
   the same business code because the UUID is part of the validator.
6. After optimistic-lock failure and rollback, existence is checked in a new
   transaction: absent is 404, present is 412.
7. Deletion is never automatically retried.
8. No audit row is mutable or deletable through this feature.
