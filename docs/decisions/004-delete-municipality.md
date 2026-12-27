# Business Decision Log — Delete Municipality

## Context

**Feature:** 004-delete-municipality

**Assessment status:** READY FOR SPECIFICATION

**Approval source:** Human-reviewed Requirements Assessment

**Date:** 2026-12-26

## Business Objective

Allow administrators to delete municipalities registered
by mistake while preserving registry integrity,
accountability and existing API behavior.

## Approved Decisions

### DEL-001 — Municipality Identification

- Delete exclusively by normalized, unique business code.
- Preserve the immutable UUID as the internal identifier.
- Deletion by UUID is excluded.

### DEL-002 — Deletion Semantics

- Perform physical deletion.
- Allow business code reuse after successful deletion.
- Exclude deleted records from retrieval and listing.
- Soft deletion and restoration are excluded.

### DEL-003 — Authorization and Eligibility

- Only authenticated ADMIN users may delete municipalities.
- No ownership or registration date restrictions apply.
- Administrators determine whether deletion is justified.
- No dual approval workflow is required.

### DEL-004 — API Contract

- Successful deletion returns HTTP 204 without content.
- Unknown or previously deleted municipalities return 404.
- Follow existing API naming and error conventions.

### DEL-005 — Audit and Traceability

Every successful deletion requires a persistent,
append-only audit record containing:

- Municipality UUID, business code and name.
- Authenticated administrator identity.
- Deletion reason.
- Deletion timestamp.

Deletion and audit persistence must be atomic.

Audit failure must roll back deletion.
Audit records must survive physical deletion.

Use Spring `ApplicationEventPublisher` and a synchronous transactional
listener in `BEFORE_COMMIT`, sharing the deletion transaction. Mandatory audit
listener registration must be verified at startup. Listener or persistence
failure must propagate and completely roll back the deletion. Asynchronous
listeners, `REQUIRES_NEW`, and an additional audit port are excluded.

### DEL-006 — Functional Scope Evolution

Previous deletion exclusions were introduced for
scope protection and testing purposes.

Municipality deletion is now an approved capability.

Preserve historical specifications unchanged.
Update the current API contract and scope tests.
Preserve unrelated restrictions.

### DEL-007 — Referential Integrity

- Reject deletion of referenced municipalities with 409.
- Reject unavailable dependency verification with 503.
- Apply a fail-closed policy.
- Prohibit cascade deletion.
- Initially use a replaceable dependency simulation
  supporting referenced, unreferenced and failure scenarios.

### DEL-008 — Accidental Deletion Safeguards

- Require a strong ETag through HTTP If-Match.
- Protect against concurrent changes and business code reuse.
- Missing precondition returns 428.
- Failed precondition returns 412.
- Verification and deletion must be atomic.

The strong ETag is derived from the immutable municipality UUID and the JPA
`Long` optimistic version. It is not derived by hashing business attributes.
No automatic deletion retry is permitted. After an optimistic-lock failure and
transaction rollback, existence must be re-evaluated in a separate transaction
to distinguish HTTP 404 from HTTP 412.

### DEL-009 — Deletion Reason

- Require the Deletion-Reason HTTP header.
- Supported value: REGISTERED_BY_MISTAKE.
- Missing, blank or unsupported values return 400.
- Persist the validated reason code.
- Free-text comments and DELETE bodies are excluded.

### DEL-010 — Administrator Identity

- Use validated JWT issuer (iss) and subject (sub).
- Both claims are mandatory for deletion.
- Missing or blank claims return 401.
- Persist both values in the audit record.
- Never trust client-supplied actor identifiers.
- Preserve unrelated authentication behavior.

### DEL-011 — ETag Exposure

- Expose strong ETags on individual retrieval
  by UUID and business code.
- Identical representations must expose identical ETags.
- Preserve existing JSON response bodies.
- Exclude creation responses and individual ETags
  in paginated lists.

### DEL-012 — Error Contract

Preserve existing RFC 9457 conventions.
Existing equivalent error codes take precedence.

| HTTP | Error code                    |
| ---- | ----------------------------- |
| 400  | INVALID_MUNICIPALITY_CODE     |
| 400  | INVALID_DELETION_REASON       |
| 400  | INVALID_IF_MATCH              |
| 401  | UNAUTHENTICATED               |
| 403  | FORBIDDEN                     |
| 404  | MUNICIPALITY_NOT_FOUND        |
| 409  | MUNICIPALITY_IN_USE           |
| 412  | MUNICIPALITY_VERSION_MISMATCH |
| 428  | PRECONDITION_REQUIRED         |
| 503  | DEPENDENCY_CHECK_UNAVAILABLE  |
| 500  | INTERNAL_ERROR                |

Internal errors must remain sanitized.

`INVALID_IF_MATCH` is the deletion-specific HTTP 400 error for a blank,
malformed, wildcard, or multiple-validator If-Match value.

### DEL-013 — Failure Precedence

Apply the following validation order:

1. Authentication and administrator identity.
2. Authorization.
3. Business code validation.
4. Deletion reason validation.
5. Municipality existence.
6. If-Match header presence.
7. If-Match syntax validation.
8. Dependency verification availability.
9. Referential integrity.
10. Strong ETag comparison.
11. Atomic deletion and audit persistence.

The first applicable failure determines the response.

Require exactly one strong ETag. A missing header returns 428
`PRECONDITION_REQUIRED`; blank, malformed, wildcard, or multiple values return
400 `INVALID_IF_MATCH`; a weak or non-matching ETag returns 412
`MUNICIPALITY_VERSION_MISMATCH`.

### DEL-014 — Dependency Verification

- Use a `MunicipalityDeletionDependencyVerifier` port and a
  `SimulatedMunicipalityDeletionDependencyVerifier` adapter.
- Enable the simulator explicitly in local and test environments only.
- Configure outcomes by normalized municipality code through YAML.
- Support `REFERENCED`, `UNREFERENCED`, and `UNAVAILABLE`.
- Default to `UNREFERENCED` only when simulation is explicitly enabled.
- Missing verifier or verification failure returns 503 and fails closed.
- Production logic must not contain hardcoded municipality business codes.

#### Approved simulator isolation clarification

When explicitly enabled, the dependency simulator requires
exactly one active Spring profile, either `local` or `test`.

Any unauthorized, missing or conflicting active profile
configuration must prevent application startup.

When disabled, the simulator must not be registered.
An unavailable dependency verifier must result in HTTP 503
at the dependency verification stage.

Approved by Wilson Koffi KOMLAN on 2026-12-27.

### DEL-015 — Audit Retention Policy

Remains open. No retention, archival, purge, or legal/compliance ownership
policy is defined by this feature.

### DEL-016 — Strong ETag and Optimistic Concurrency

- Use a strong ETag derived from the immutable municipality UUID and a JPA
  `@Version` field of type `Long`.
- Add a forward-applicable Flyway migration for the version column.
- Do not hash business attributes and do not use pessimistic locking.
- Delete the managed, versioned entity so JPA optimistic locking protects the
  delete.
- Every representation-changing write must increment the version and invalidate
  the ETag.
- Combining UUID and version prevents stale validators and business-code reuse
  from authorizing deletion.
- After an optimistic-lock failure and rollback, re-evaluate existence in a
  separate transaction to distinguish 404 from 412.
- Never automatically retry deletion.

## Decision Status

| ID      | Decision                    | Status   | Blocking stage          |
| ------- | --------------------------- | -------- | ----------------------- |
| DEL-014 | Dependency verification     | APPROVED | None                    |
| DEL-015 | Audit retention policy      | OPEN     | Non-blocking governance |
| DEL-016 | Strong ETag and concurrency | APPROVED | None                    |

## Approved Architectural Direction

The following guidance applies to technical planning:

- Modular monolith.
- Domain Events using Spring ApplicationEventPublisher.
- Synchronous BEFORE_COMMIT transactional listener.
- Shared PostgreSQL transaction.
- Dedicated audit module.
- Flyway migration.
- Kafka and Transactional Outbox excluded from this feature.

## Human Technical Design Review Amendments

On 2026-12-26, Wilson Koffi KOMLAN approved DEL-014 and DEL-016, confirmed
DEL-005, and authorized application-specific amendments to DEL-008, DEL-012,
and DEL-013 for the If-Match error classification and validation precedence
described above. The rationale is to retain fail-closed dependency behavior,
adopt standard JPA optimistic concurrency without business-attribute hashing
or row locks, preserve atomic event-driven auditing, and make malformed
preconditions distinguishable from stale versions.

After the technical design review, Wilson Koffi KOMLAN explicitly approved the
overall technical implementation plan on 2026-12-26. Approval includes all
previously validated technical decisions and PostgreSQL append-only audit
enforcement through Flyway V3, including database constraints and a trigger
that rejects audit-row `UPDATE` and `DELETE` operations. This approval does not
define an audit retention policy.

## Governance

DEL-001 through DEL-014 and DEL-016 are human-approved or confirmed decisions.
DEL-015 remains open and non-blocking.

Preserve decision identifiers throughout specification,
planning, task generation and implementation.

Do not silently override approved decisions.
Report contradictions for human review.

Open decisions must remain explicitly identifiable. The technical plan and
Flyway V3 audit enforcement are approved; DEL-015 remains open and
non-blocking.
