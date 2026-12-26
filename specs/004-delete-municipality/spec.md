# Feature Specification: Delete Municipality

**Feature Branch**: `learning/applied-ai-and-enablement`

**Created**: 2026-12-26

**Status**: Approved

**Approved by**: Wilson Koffi KOMLAN

**Approval date**: 2026-12-26

**Approval scope**: Functional specification

**Decision baseline**: DEL-001 through DEL-014 and DEL-016; DEL-015 remains open

**Input**: User description: "As an administrator, I want to delete a municipality that was registered by mistake, so that the reliability of the municipality registry is maintained. Respect existing approved business decisions, project governance and engineering conventions. Preserve decision traceability."

## User Scenarios & Testing _(mandatory)_

### User Story 1 - Delete an erroneous municipality (Priority: P1)

As an authenticated administrator, I can delete an existing municipality identified by its normalized business code when it was registered by mistake.

**Why this priority**: This is the primary capability and directly restores the reliability of the municipality registry.

**Independent Test**: An authenticated administrator can submit a valid deletion request for an eligible municipality and verify that it is no longer retrievable or listed and cannot be treated as an existing record by a repeated deletion attempt.

**Acceptance Scenarios**:

1. **Given** an existing, unreferenced municipality, **When** an authenticated administrator provides its business code, a `Deletion-Reason: REGISTERED_BY_MISTAKE` header, and its current strong `ETag` in the `If-Match` header, **Then** the municipality is physically deleted and HTTP 204 is returned without content.
2. **Given** a municipality has been successfully deleted, **When** an administrator or other registry user attempts to retrieve or list it, **Then** it is absent from the registry.
3. **Given** a municipality has been successfully deleted, **When** a new municipality uses the released business code, **Then** the code can be registered again.
4. **Given** two concurrent deletion requests use the same current strong ETag for one municipality, **When** both requests are evaluated, **Then** at most one succeeds and the other cannot delete the municipality; the first applicable failure in the approved precedence determines its response.

---

### User Story 2 - Prevent unsafe deletion (Priority: P1)

As an administrator, I receive a clear rejection when a municipality cannot be safely deleted or when my request no longer applies to its current version.

**Why this priority**: Preventing destructive or stale operations preserves registry integrity and protects related records.

**Independent Test**: Submit deletion requests for a referenced municipality, an unavailable dependency check, a stale version, and a missing version condition, and verify that each is rejected with the approved outcome and that the municipality remains unchanged.

**Acceptance Scenarios**:

1. **Given** a municipality is referenced by a dependent record, **When** an authenticated administrator requests deletion, **Then** the request is rejected as a conflict and the municipality remains registered.
2. **Given** dependency usage cannot be verified, **When** an authenticated administrator requests deletion, **Then** the request is rejected as temporarily unavailable and the municipality remains registered.
3. **Given** the municipality has changed or its business code has been reused for a different registration, **When** a stale version condition is supplied, **Then** deletion is rejected as a version mismatch.
4. **Given** the municipality exists and is eligible, **When** the version condition is absent, **Then** deletion is rejected as requiring a precondition.
5. **Given** the original municipality has been physically deleted and a new municipality has subsequently been registered with the same business code, **When** a deletion request supplies the previously issued ETag for the deleted municipality, **Then** the new municipality is not deleted and the stale ETag is rejected as a version mismatch.
6. **Given** a municipality changes while a deletion request is in progress, **When** the request reaches atomic version verification and deletion, **Then** the stale version cannot authorize deletion and the municipality remains registered.

---

### User Story 3 - Require accountable deletion history (Priority: P1)

As an authorized registry owner, I can rely on deletion being reported as successful only when its mandatory durable audit record has also been persisted.

**Why this priority**: Audit persistence and deletion are one indivisible business outcome, so deletion is never independently deliverable without its mandatory audit guarantees.

**Independent Test**: Delete an eligible municipality, verify that one append-only audit record survives, and simulate audit persistence failure to verify that deletion rolls back and is not reported as successful.

**Acceptance Scenarios**:

1. **Given** a valid successful deletion, **When** the operation completes, **Then** an audit record contains the municipality UUID, business code, name, validated administrator issuer and subject, deletion reason, and deletion time.
2. **Given** an eligible municipality and an otherwise valid request, **When** audit persistence fails, **Then** HTTP 500 with `INTERNAL_ERROR` is returned, the deletion is rolled back, the municipality remains registered, and deletion is not reported as successful.
3. **Given** an audit record exists, **When** the corresponding municipality is deleted, **Then** the audit record remains available and cannot be altered or removed through this feature.

---

### Edge Cases

- A malformed or unsupported municipality business code is rejected before deletion is attempted.
- Missing, blank, or unsupported deletion reasons are rejected.
- A municipality that is unknown or was previously deleted is reported as not found.
- A missing or blank authenticated administrator issuer or subject is rejected as unauthenticated.
- A valid authenticated user without administrator privileges is rejected as forbidden.
- A blank, malformed, wildcard, or multiple-ETag `If-Match` value is rejected as an invalid request.
- A weak or non-matching `If-Match` value cannot authorize deletion.
- A deletion request never cascades into related records.
- When multiple invalid conditions apply, the documented failure precedence determines the single response.
- Internal failures do not expose sensitive internal details.

## Requirements _(mandatory)_

### Functional Requirements

- **FR-001**: The system MUST allow an authenticated user with ADMIN privileges to request physical deletion of a municipality by its normalized, unique business code. (DEL-001, DEL-002, DEL-003)
- **FR-002**: The immutable municipality UUID MUST remain the internal identifier and MUST NOT be accepted as the deletion lookup identifier. (DEL-001)
- **FR-003**: The system MUST require the `Deletion-Reason` HTTP header with the supported value `REGISTERED_BY_MISTAKE`; missing, blank, or unsupported values MUST return HTTP 400 with `errorCode` `INVALID_DELETION_REASON` and MUST NOT delete the municipality. DELETE bodies and free-text comments are excluded. (DEL-009, DEL-012)
- **FR-004**: The system MUST require exactly one strong `ETag` through the HTTP `If-Match` header for deletion. A missing header MUST return HTTP 428 with `errorCode` `PRECONDITION_REQUIRED`; a blank, malformed, wildcard, or multiple-ETag value MUST return HTTP 400 with `errorCode` `INVALID_IF_MATCH`; a weak or non-matching ETag MUST return HTTP 412 with `errorCode` `MUNICIPALITY_VERSION_MISMATCH`. Resource version verification and deletion MUST be atomic. (DEL-008, DEL-012, DEL-016)
- **FR-005**: The system MUST expose the same strong `ETag` for equivalent individual municipality representations retrieved by UUID or business code, while preserving existing JSON response bodies. Creation responses and individual `ETag` values in paginated lists are excluded. (DEL-011)
- **FR-006**: The system MUST verify whether the municipality is referenced and MUST reject deletion with HTTP 409 and `errorCode` `MUNICIPALITY_IN_USE` if any reference exists. (DEL-007, DEL-012)
- **FR-007**: The system MUST reject deletion with HTTP 503 and `errorCode` `DEPENDENCY_CHECK_UNAVAILABLE` when dependency verification is unavailable and MUST NOT proceed without confirmed eligibility. (DEL-007, DEL-012)
- **FR-008**: The system MUST NOT cascade deletion to referenced records or otherwise delete related business data. (DEL-007)
- **FR-009**: A successful deletion MUST permanently remove the municipality, exclude it from subsequent retrieval and listing, release its business code for reuse, and return HTTP 204 without content. (DEL-002, DEL-004)
- **FR-010**: Requests for unknown or previously deleted municipalities MUST return HTTP 404 with `errorCode` `MUNICIPALITY_NOT_FOUND`. (DEL-004, DEL-012)
- **FR-011**: Every successful deletion MUST create a persistent, append-only audit record containing the municipality UUID, business code, name, administrator issuer and subject, deletion reason, and deletion timestamp. (DEL-005)
- **FR-012**: Deletion and its audit record creation MUST be atomic; failure to create the audit record MUST leave the municipality registered. (DEL-005)
- **FR-013**: The audit record MUST survive physical deletion of the municipality. (DEL-005)
- **FR-014**: The system MUST derive administrator identity only from validated JWT `iss` and `sub` claims; client-supplied actor identifiers MUST NOT be accepted. Both values MUST be persisted in the deletion audit record. (DEL-010)
- **FR-015**: Missing or blank JWT `iss` or `sub` claims MUST return HTTP 401 with `errorCode` `UNAUTHENTICATED`. (DEL-010, DEL-012)
- **FR-016**: A non-ADMIN authenticated user MUST return HTTP 403 with `errorCode` `FORBIDDEN`, while no ownership or registration-age restriction applies to administrators. (DEL-003, DEL-012)
- **FR-017**: Invalid municipality business codes MUST return HTTP 400 with `errorCode` `INVALID_MUNICIPALITY_CODE`. All deletion errors MUST preserve existing RFC 9457 conventions, reuse existing equivalent error codes under their exact names, and sanitize internal errors as `INTERNAL_ERROR` with HTTP 500. (DEL-004, DEL-012)
- **FR-018**: The system MUST evaluate deletion failures in this order: authentication and administrator identity, authorization, business-code validation, deletion-reason validation, municipality existence, version-condition presence, If-Match syntax validation, dependency verification availability, referential integrity, strong-version comparison, then atomic deletion and audit persistence. (DEL-008, DEL-012, DEL-013)
- **FR-019**: The deletion capability MUST preserve the historical behavior covered by prior specifications except where this approved feature explicitly adds deletion, exposes individual retrieval version identifiers, and updates related contract or scope assertions. (DEL-006)

### Public API Behavior Matrix

| Condition                                                                                           | HTTP Status | `errorCode` or Success Behavior |
| --------------------------------------------------------------------------------------------------- | ----------- | ------------------------------- |
| Eligible municipality, valid administrator, valid `Deletion-Reason`, and matching strong `If-Match` | 204         | No response content             |
| Invalid municipality business code                                                                  | 400         | `INVALID_MUNICIPALITY_CODE`     |
| Missing, blank, or unsupported `Deletion-Reason`                                                    | 400         | `INVALID_DELETION_REASON`       |
| Blank, malformed, wildcard, or multiple ETags in `If-Match`                                        | 400         | `INVALID_IF_MATCH`              |
| Unauthenticated caller or missing/blank JWT `iss` or `sub`                                          | 401         | `UNAUTHENTICATED`               |
| Authenticated caller without ADMIN privileges                                                       | 403         | `FORBIDDEN`                     |
| Unknown or previously deleted municipality                                                          | 404         | `MUNICIPALITY_NOT_FOUND`        |
| Municipality is referenced                                                                          | 409         | `MUNICIPALITY_IN_USE`           |
| Weak or non-matching strong ETag in `If-Match`                                                      | 412         | `MUNICIPALITY_VERSION_MISMATCH` |
| Missing `If-Match`                                                                                  | 428         | `PRECONDITION_REQUIRED`         |
| Dependency verification unavailable                                                                 | 503         | `DEPENDENCY_CHECK_UNAVAILABLE`  |
| Internal failure, including audit persistence failure                                               | 500         | `INTERNAL_ERROR`                |

All error responses use the existing RFC 9457 conventions. If multiple failures apply, only the first failure in the precedence defined by FR-018 determines the response. Error responses expose no unsanitized internal details.

### Key Entities _(include if feature involves data)_

- **Municipality**: A registered municipal record identified externally by a unique normalized business code and internally by an immutable UUID, with a name and current version.
- **Deletion Request**: An administrator's intent to delete a municipality, including the business code, deletion reason, and strong version condition.
- **Municipality Deletion Audit Record**: An immutable historical record containing the deleted municipality identity and name, administrator identity, reason code, and deletion time.

## Success Criteria _(mandatory)_

### Measurable Outcomes

- **SC-001**: In local and test environments using the approved simulator, 100% of valid deletion requests for eligible municipalities with an available and favorable (`UNREFERENCED`) dependency verification outcome complete with no response content and make the municipality absent from individual retrieval and listing.
- **SC-002**: 100% of successful deletions produce exactly one durable audit record before the outcome is reported as successful.
- **SC-003**: 100% of rejected deletions leave the municipality and its eligibility state unchanged.
- **SC-004**: 100% of repeated, unknown, referenced, stale, missing-precondition, unavailable-verification, unauthorized, and unauthenticated deletion cases produce their approved outcomes.
- **SC-007**: No audit record created by this feature is lost when its municipality is physically deleted.

## Assumptions

- Existing authentication and role validation remain authoritative for determining whether a caller is an authenticated administrator.
- Municipality codes used for deletion follow the same normalization and validation rules already established by municipality registration and retrieval.
- “Registered by mistake” is represented exclusively by the approved `REGISTERED_BY_MISTAKE` reason code; free-text justification is outside this feature.
- Dependency verification reports only referenced, unreferenced, or unavailable outcomes; any inability to establish eligibility fails closed.
- Audit retention, eventual archival, and deletion are governed separately; this feature only guarantees append-only persistence beyond the deleted municipality record.
- Existing consumers are expected to handle the addition of strong `ETag` values on individual retrieval responses without changes to existing JSON response bodies.

## Business Decision Traceability

Preserve approved business decisions and their original identifiers.

| Decision ID | Business Decision                                                                                       | Related Requirements                       | Approval Source                                                     | Status   |
| ----------- | ------------------------------------------------------------------------------------------------------- | ------------------------------------------ | ------------------------------------------------------------------- | -------- |
| DEL-001     | Delete by normalized unique business code; preserve UUID internally; exclude UUID deletion              | FR-001, FR-002                             | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-002     | Use physical deletion, permit code reuse, and exclude deleted records from retrieval and listing        | FR-001, FR-009                             | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-003     | Restrict deletion to authenticated ADMIN users without ownership or age restrictions                    | FR-001, FR-016                             | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-004     | Use no-content success, not-found for unknown or deleted records, and existing naming/error conventions | FR-009, FR-010, FR-017                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-005     | Require atomic, persistent, append-only deletion audit data that survives physical deletion             | FR-011, FR-012, FR-013                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-006     | Approve deletion as a functional scope evolution while preserving unrelated historical specifications   | FR-019                                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-007     | Reject referenced municipalities and unavailable dependency checks; fail closed; prohibit cascades      | FR-006, FR-007, FR-008                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-008     | Require a strong ETag through If-Match and atomic verification/deletion safeguards                      | FR-004                                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-009     | Require the Deletion-Reason header with `REGISTERED_BY_MISTAKE` and exclude comments and request bodies | FR-003                                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-010     | Derive administrator issuer and subject from validated authentication claims                            | FR-011, FR-014, FR-015                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-011     | Expose strong equivalent version identifiers on individual retrieval without changing bodies            | FR-005, FR-019                             | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-012     | Preserve the approved structured error contract and sanitized internal errors                           | FR-017                                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-013     | Apply the approved validation and failure precedence                                                    | FR-018                                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-014     | Dependency eligibility is verified with the approved fail-closed outcomes                              | FR-006, FR-007, FR-008                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |
| DEL-015     | OPEN: Audit retention policy remains a non-blocking governance decision                                 | Assumption only; no retention policy added | [Approved decision log](/docs/decisions/004-delete-municipality.md) | OPEN     |
| DEL-016     | Strong ETag and concurrency safeguards are approved without changing the functional outcomes           | FR-004, FR-005, FR-009                     | [Approved decision log](/docs/decisions/004-delete-municipality.md) | APPROVED |

## Functional Scope Boundaries

### In Scope

- Deleting a municipality registered by mistake.
- Physical removal, business-code reuse, and exclusion of deleted records from retrieval and listing.
- Administrator authorization, validated JWT `iss` and `sub` identity, `Deletion-Reason`, and strong `ETag`/`If-Match` safeguards.
- Referential-integrity and dependency-availability checks with fail-closed behavior.
- Persistent append-only deletion audit traceability.
- Approved public deletion and individual-retrieval version behavior.

### Out of Scope

- Deletion by municipality UUID.
- Soft deletion, restoration, or archival of the municipality itself.
- Cascade deletion.
- Ownership or registration-age eligibility restrictions.
- Dual approval.
- Additional deletion reasons or free-text comments.
- Deletion request bodies.
- A production dependency verifier; production dependency integration remains a separate, future scope.
- Audit retention policy.

### Approved Production Availability Clarification

A successful deletion requires an available and favorable dependency verification
outcome. The production dependency verifier is outside feature 004. Until a
production verifier is available, deletion requests that reach dependency
verification without an available verifier fail closed with HTTP 503 and
`errorCode` `DEPENDENCY_CHECK_UNAVAILABLE`. This occurs at the dependency
verification availability step in the existing DEL-013 failure precedence.
Successful deletion scenarios are validated in local and test environments
using the approved DEL-014 simulator; this clarification does not modify
DEL-014 or authorize a production dependency integration.

**Approved clarification**: Wilson Koffi KOMLAN, 2026-12-26. This clarification
resolves production availability scope without changing the approved decision
history or identifiers.

### Business Constraints

- Only authenticated administrators may delete.
- A deletion must not proceed until dependency eligibility is confirmed.
- A successful deletion and its audit record must be committed together.
- Approved decisions DEL-001 through DEL-014 and DEL-016 are authoritative and must remain traceable.
- DEL-015 remains open and must not be silently converted into an approved retention policy.

## Functional Compatibility

| Existing Behavior                                                                 | Expected Behavior                                                                                                                | Change Required           | Justification                                                                        |
| --------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------- | ------------------------- | ------------------------------------------------------------------------------------ |
| Municipalities can be registered and retrieved or listed                          | Registrations, retrieval, and listing remain supported; successfully deleted municipalities disappear from retrieval and listing | Yes                       | DEL-002 and DEL-006 explicitly evolve the scope to include deletion                  |
| Individual retrieval by UUID or business code returns the existing representation | The response body is unchanged, while an equivalent strong version identifier is exposed for the same representation             | Yes                       | DEL-011 authorizes version exposure for safe deletion                                |
| Creation and paginated listing behavior are unchanged                             | No individual version identifier is added to creation responses or entries in paginated lists                                    | No                        | DEL-011 excludes those surfaces                                                      |
| Existing error conventions use structured problem responses                       | Deletion uses the existing convention and approved deletion outcomes                                                             | No                        | DEL-004 and DEL-012 preserve compatibility                                           |
| Existing authentication behavior remains in place                                 | Deletion adds mandatory validated JWT `iss` and `sub` claims only for this operation                                             | No for unrelated behavior | DEL-010 limits the change to deletion while requiring trusted administrator identity |

## Outstanding Decisions

| Decision ID | State    | Open Question                                                                                  | Owner            | Blocking Stage   |
| ----------- | -------- | ---------------------------------------------------------------------------------------------- | ---------------- | ---------------- |
| DEL-015     | OPEN     | What retention policy governs deletion audit records?                                          | Governance owner | NON_BLOCKING     |
