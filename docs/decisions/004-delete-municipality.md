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
| 401  | UNAUTHENTICATED               |
| 403  | FORBIDDEN                     |
| 404  | MUNICIPALITY_NOT_FOUND        |
| 409  | MUNICIPALITY_IN_USE           |
| 412  | MUNICIPALITY_VERSION_MISMATCH |
| 428  | PRECONDITION_REQUIRED         |
| 503  | DEPENDENCY_CHECK_UNAVAILABLE  |
| 500  | INTERNAL_ERROR                |

Internal errors must remain sanitized.

### DEL-013 — Failure Precedence

Apply the following validation order:

1. Authentication and administrator identity.
2. Authorization.
3. Business code validation.
4. Deletion reason validation.
5. Municipality existence.
6. If-Match header presence.
7. Dependency verification availability.
8. Referential integrity.
9. Strong ETag comparison.
10. Atomic deletion and audit persistence.

The first applicable failure determines the response.

## Outstanding Decisions

| ID      | Decision                        | Status   | Blocking stage          |
| ------- | ------------------------------- | -------- | ----------------------- |
| DEL-014 | Dependency simulation mechanics | DEFERRED | Technical design        |
| DEL-015 | Audit retention policy          | OPEN     | Non-blocking governance |
| DEL-016 | Strong ETag generation strategy | DEFERRED | Technical design        |

## Approved Architectural Direction

The following guidance applies to technical planning:

- Modular monolith.
- Domain Events using Spring ApplicationEventPublisher.
- Synchronous BEFORE_COMMIT transactional listener.
- Shared PostgreSQL transaction.
- Dedicated audit module.
- Flyway migration.
- Kafka and Transactional Outbox excluded from this feature.

## Governance

DEL-001 through DEL-013 are human-approved decisions.

Preserve decision identifiers throughout specification,
planning, task generation and implementation.

Do not silently override approved decisions.
Report contradictions for human review.

Deferred decisions must remain explicitly identifiable.
