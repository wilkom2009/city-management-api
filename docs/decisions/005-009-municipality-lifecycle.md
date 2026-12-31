# City Management API — Municipality lifecycle decisions

**Decision date** 2026-12-31

**Status** Approved scope and business rules

**Features** 005–009

This record consolidates the second requirements assessment and subsequent human decisions. UPD identifiers follow assessment V2. In V1, UPD-002 referred to security. In V2, security is covered by UPD-007. The original update request now belongs to **008**.

Keep historical specifications and [deletion decisions](004-delete-municipality.md) intact. Evolve the cumulative API contract and scope tests with each feature. This record does not authorize implementation of all five features at once.

## Delivery sequence and traceability

| Feature | Deliverable                                | Decisions                   | Acceptance evidence                                                                                               |
| ------- | ------------------------------------------ | --------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| 005     | Administrative Subdivision Reference Data  | UPD-002                     | Active catalog is readable. Deactivation preserves links. Existing registrations remain usable during transition. |
| 006     | Data Reconciliation & Migration Audit      | UPD-003, 004, 009           | A rejected run leaves evidence and no business changes. An approved mapping applies only to revalidated data.     |
| 007     | Territorial Name Uniqueness & Registration | UPD-002, 004, 005, 009      | V2 registration works. Mandatory membership and scoped uniqueness hold under concurrent writes and direct SQL.    |
| 008     | Update Municipality with Audit             | UPD-001, 004, 006, 007, 009 | Conditional updates preserve identity, prevent lost updates and commit with their audit record.                   |
| 009     | Centralized Audit History & Access Control | UPD-008                     | Authorized history reads are traceable. Unauthorized roles cannot read or alter history.                          |

**Immediate scope — 005 only.** Establish the reference table, versioned data, active lookup and nullable association. Defer reconciliation, mandatory membership, registration V2, update operations and audit-history APIs to their respective features.

## UPD-001 — Update contract

Use `PATCH /api/v1/municipalities/by-code/{code}`. Only `name` is editable. UUID, business code and subdivision are immutable through this operation. The server manages the version. Reason and comment describe the operation.

Reject an empty body, a missing, null or blank name, unknown properties and attempts to set protected fields. Apply security, request validation and concurrency checks even when the submitted name appears unchanged.

Return **200** with the current representation and strong ETag. Compare the cleaned official name with the stored official name to detect change. An exact match causes no write, version increment or business audit. A spelling correction such as Malaga → Málaga is a real change even when both names have the same comparison key.

## UPD-002 — Subdivision reference data

Maintain `administrative_subdivision` through versioned Flyway migrations. Store a UUID primary key, globally unique business code, official name, ISO 3166-1 alpha-2 country code and active flag. Expose a read endpoint listing active subdivisions and their business codes. A full territorial hierarchy, catalog administration API and external synchronization are outside 005.

Each subdivision can contain multiple municipalities. The target model requires exactly one subdivision per municipality through `administrative_subdivision_id`. Add the foreign key as nullable during expansion. Prevent deletion of a referenced subdivision. Deactivation preserves existing associations. New registrations require an active subdivision. Approved historical mappings may reference inactive subdivisions.

## UPD-003 — Controlled migration and reconciliation

The data owner supplies and validates an explicit CSV mapping with `municipality_code` and `subdivision_code`. The technical team executes reconciliation. The Tech Lead reviews the report and authorizes application. Never infer a default area or silently correct source records.

1. **Expand.** Introduce the catalog and nullable foreign key in 005.
2. **Reconcile.** In 006, validate the entire mapping against current records. Report malformed rows, missing assignments, unknown codes, multiple assignments and normalized-name collisions within a subdivision. Block application on any unresolved anomaly.
3. **Backfill.** Apply only the approved mapping. Verify file identity, municipality UUIDs and current data again before writing. A reused business code must never redirect an approved mapping to another municipality. Stop and request renewed validation if the approved data changed.
4. **Enforce.** In 007, account for writes since reconciliation. Close the legacy write path, recheck completeness and collisions, and prevent conflicting writes between final validation and constraint activation. Block cutover if any check fails.

### Reconciliation evidence

- `reconciliation_run` records the run ID, source filename and SHA-256 checksum, operator, timestamps, total, valid and rejected row counts, status, approver and approval time.
- `reconciliation_item` records the item and run IDs, source code, resolved municipality UUID when available, previous and proposed subdivisions, outcome and diagnostic code/message. Retain enough source context to diagnose unresolved references.
- Successful path: `RECEIVED → VALIDATING → PENDING_APPROVAL → APPROVED → APPLYING → COMPLETED`. Validation or human rejection ends in `REJECTED`. Application failure ends in `FAILED`.
- Detect previously processed files, preserve correction attempts separately and protect finalized history from edits. Retain failure evidence even if business changes roll back. Never report rolled-back assignments as applied.

## UPD-004 — Official spelling and comparison

Trim outer whitespace and collapse redundant internal whitespace to one space. Store the official name in Unicode NFC, preserving case, accents and punctuation. Derive a separate internal comparison key insensitive to case and accents. Clients cannot supply it. Use the same comparison semantics for registration, reconciliation, migration, update and database enforcement.

| Inputs                     | Same key? | Consequence within one subdivision                                            |
| -------------------------- | --------- | ----------------------------------------------------------------------------- |
| Málaga / MALAGA            | Yes       | Reject a different municipality. Allow a spelling correction on the same one. |
| São Paulo / sao paulo      | Yes       | Reject duplicate registration.                                                |
| Saint-Denis / Saint Denis  | No        | Hyphen remains significant.                                                   |
| L'Hospitalet / Lhospitalet | No        | Apostrophe remains significant.                                               |
| Barcelona / Barcelone      | No        | Translations and linguistic aliases are outside scope.                        |

The same key is permitted in different subdivisions. Global business-code uniqueness remains unchanged.

## UPD-005 — Registration compatibility

Introduce `POST /api/v2/municipalities` with mandatory `subdivisionCode` alongside `code` and `name`. Deprecate V1 registration during the transition. Retire V1 creation before mandatory enforcement if it cannot resolve an authoritative subdivision. Keep compatible V1 operations available. Never invent a subdivision for legacy clients.

Proposed V2 error mapping for contract review: **400** for missing or malformed subdivision input, **422** for unknown or inactive subdivisions. Preserve the existing duplicate-code conflict. Use **409** `MUNICIPALITY_NAME_ALREADY_EXISTS` for a territorial name conflict. Return **201** on success.

## UPD-006 — Conditional writes

Require a current strong `If-Match` validator derived from UUID and version. Check the precondition atomically with the write. A stale validator fails even for an otherwise valid no-op.

| Condition after applicable prior checks                            | HTTP result                               |
| ------------------------------------------------------------------ | ----------------------------------------- |
| Missing precondition                                               | 428                                       |
| Malformed validator                                                | 400                                       |
| Municipality absent                                                | 404                                       |
| Stale version or different UUID, including reuse of a deleted code | 412                                       |
| Name already held by another municipality in the subdivision       | 409                                       |
| Effective change                                                   | 200 with incremented version and new ETag |
| Valid no-op                                                        | 200 with unchanged version and ETag       |

Test competing updates from the same version, update versus delete, update versus registration and deletion followed by code reuse. Prevent lost updates, resurrection and duplicate names.

## UPD-007 — Authorization, justification and atomic audit

Authenticate before authorization and business validation. Require an authenticated ADMIN and validated JWT `iss` and `sub`. Reject absent or invalid credentials and missing or blank identity claims with **401**. Return **403** for an authenticated non-admin. Never trust a client-supplied audit identity.

Require a structured reason: `DATA_CORRECTION`, `OFFICIAL_RENAMING`, `ADMINISTRATIVE_DECISION` or `OTHER`. A comment is mandatory for `OTHER` and optional otherwise.

Record one append-only `municipality_update_audit` entry for each committed effective change. Include audit ID, municipality UUID and code, JSONB before/after values for changed fields only, old/new versions, reason, comment, actor issuer and subject, timestamp and correlation ID.

Use the synchronous transactional `BEFORE_COMMIT` pattern. Audit failure rolls back the update. A rejected or unchanged request creates no update audit. Preserve history after deletion and distinguish successive municipalities sharing a reused code.

## UPD-008 — Audit access and retention

Defer centralized history to 009. Provide paginated creation, update and deletion history where records exist, with filters for operation, actor, period and correlation ID. Use municipality UUID for identity-specific lookup. Trace audit access itself. Do not fabricate historical events.

Reserve audit reads for AUDITOR. ADMIN or READER alone grants no audit access. AUDITOR may read municipalities but cannot mutate them through that role. No application role may edit audit history.

Keep retention configurable. Disable automatic purge until governance approves a policy. Archival is deferred. Reconciliation operational evidence remains a separate concern.

## UPD-009 — Database enforcement

PostgreSQL owns the canonical comparison key. Application checks must use the same database semantics and provide early feedback. The database must derive the key from the official name even on direct SQL writes. Enforce non-null keys and subdivision IDs at cutover.

Target constraint on `municipality`:

```sql
CONSTRAINT uk_municipality_subdivision_name
    UNIQUE (administrative_subdivision_id, normalized_name)
```

Translate only this named uniqueness violation to the territorial name conflict. Preserve other integrity failures. Verify that competing equivalent names in one subdivision produce one winner and one conflict, while equal names in separate subdivisions both succeed.

## Open details for the owning feature

| Feature | Resolve before the relevant implementation                                                                                                                                                                                                   |
| ------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 005     | Authoritative catalog and initial entries, code format, lookup route, access policy, response and ordering.                                                                                                                                  |
| 006     | CSV format and limits, report export, replay policy, approval evidence, failure recovery and transaction boundaries. Agree on the database comparison function before detecting collisions.                                                  |
| 007     | Consumer migration and V1 retirement plan, write coordination at cutover, final error contract, Unicode edge cases and PostgreSQL calculation mechanism. Verify function volatility before selecting a generated column or index expression. |
| 008     | Reason/comment limits, precedence for simultaneous errors, correlation ID source and treatment of weak or multiple validators.                                                                                                               |
| 009     | History routes, availability of creation audit data, combined-role policy, access-log protection and retention schedule.                                                                                                                     |

## Handoff and human approval

Reference applicable UPD IDs in each feature specification, acceptance scenario and test proposal. Requirements Analyst reports unresolved decisions. The human owner approves scope. Test Designer supplies tests and execution evidence for review. After explicit approval, the implementer changes production code without weakening tests. An independent reviewer compares requirements, tests and implementation. The Tech Lead decides whether to integrate. Agents do not commit or push.
