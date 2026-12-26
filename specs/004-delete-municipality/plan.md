# Implementation Plan: Delete Municipality

**Feature Branch**: `004-delete-municipality` | **Working Branch**: `learning/applied-ai-and-enablement` | **Date**: 2026-12-26 | **Spec**: [spec.md](./spec.md)

**Status**: Approved

**Approved by**: Wilson Koffi KOMLAN

**Approval date**: 2026-12-26

**Approval scope**: Overall technical implementation plan, all previously
validated technical decisions, and PostgreSQL append-only audit enforcement
through Flyway V3, including database constraints and trigger-based rejection
of `UPDATE` and `DELETE`.

**Authorization Boundary**: DEL-001 through DEL-014 and DEL-016 are approved;
DEL-005 is confirmed. DEL-015 remains open and non-blocking. The approved plan
authorizes implementation in a subsequent workflow; this revision does not
modify application code or generate tasks.

**Input**: Approved Delete Municipality specification, `docs/decisions/004-delete-municipality.md`,
existing implementation, and `.specify/memory/constitution.md`.

## Summary

Add `DELETE /api/v1/municipalities/by-code/{code}` for authenticated ADMIN
users, requiring `Deletion-Reason: REGISTERED_BY_MISTAKE` and a strong
`If-Match` validator. Keep business-code validation and failure precedence at
the feature boundary, load and verify the managed municipality in one PostgreSQL
transaction, check dependency eligibility through a replaceable port, and
physically delete only when all conditions pass. Publish a municipality deletion
domain event with `ApplicationEventPublisher`; a dedicated Audit feature handles
it synchronously at `BEFORE_COMMIT`, persists an immutable audit row without a
foreign key to Municipality, and shares the same transaction. Any audit failure
rolls back the physical deletion.

Expose the same strong ETag on individual retrieval by UUID and business code
without changing their JSON bodies. DEL-016 derives it from the immutable UUID
and JPA `@Version` `Long`, invalidates it on every representation-changing
write, and uses optimistic locking for deletion. No business attributes are
hashed and no pessimistic lock is used. DEL-014 uses a feature-owned verifier
port and an explicitly enabled local/test simulator configured by normalized
code; missing or failed verification fails closed with 503.

## Technical Context

**Language/Version**: Java 21.

**Primary Dependencies**: Spring Boot 4.2.0, Spring MVC, Spring Data JPA,
Hibernate ORM, Jakarta Persistence, Spring Security OAuth2 Resource Server/JWT,
Spring transaction events, Lombok, Flyway, and PostgreSQL. No new dependency is
required.

**Storage**: Existing PostgreSQL `municipality` table gains a non-null `version`
`bigint` column for JPA optimistic locking, plus a new append-only
`municipality_deletion_audit` table in forward-applicable Flyway migrations.

**Testing**: JUnit Jupiter, Mockito, Spring MockMvc, Spring Security Test, and
Testcontainers PostgreSQL. Full verification uses `./mvnw clean test`.

**Target Platform**: Java 21 JVM REST service backed by PostgreSQL.

**Project Type**: Modular monolith / versioned REST API.

**Performance Goals**: No new request-volume or latency target is approved.
Deletion performs one municipality read, one in-process dependency
verification, one physical delete, and one audit insert; it does not scan the
municipality table.

**Constraints**: Preserve the existing API, JSON response bodies, registration
and listing behavior, JWT verification, RFC 9457 error convention, and
deny-by-default security. Do not add a request body, UUID deletion, cascade,
soft deletion, restoration, ownership/age restrictions, Kafka, or Transactional
Outbox. Audit retention is not specified by this feature. PII-like JWT claims
are limited to the required validated issuer and subject and must not be logged.

**Scale/Scope**: One cumulative DELETE operation, ETag headers on the two
individual GET operations, feature-owned deletion inputs/exceptions/verifier,
one audit module, Flyway migrations for versioning and audit, shared error
additions, focused tests, and cumulative API contract updates.

## Constitution Check

### Pre-design gate

| Principle | Assessment |
|---|---|
| I. Modular Monolith and Feature-Owned Boundaries | Pass. Municipality owns deletion orchestration and the dependency-check port; Audit owns persistence of historical deletion records; shared infrastructure owns Problem Details. |
| II. SOLID, KISS, and YAGNI | Pass. A single feature-local verifier port isolates the approved temporary simulation. Existing Spring transaction, repository, security, mapper, and Flyway capabilities are reused; no messaging or generic audit framework is added. |
| III. Test-Driven Development | Pass as an implementation constraint. Tasks must add failing behavior, rollback, security, concurrency, contract, and regression tests before production changes. |
| IV. Security by Design | Pass. JWT identity is taken only from the validated principal, role enforcement is scoped to the DELETE route, headers are validated, errors are sanitized, and issuer/subject are excluded from logs. |
| V. Database Integrity and Versioned Migrations | Pass. The delete and audit insert share one PostgreSQL transaction, JPA owns versioned delete concurrency, the audit row has no municipality foreign key, and approved Flyway migrations own the schema. DEL-015 remains open but non-blocking. |
| VI. Human Approval for Significant Decisions | Pass. DEL-001 through DEL-014 and DEL-016 are approved or confirmed, and the overall technical plan was explicitly approved by Wilson Koffi KOMLAN on 2026-12-26. |
| VII. Evidence-Based Completion | Pass. Planning makes no completion claim. The quickstart requires focused tests, PostgreSQL integration/concurrency evidence, and `./mvnw clean test`. |

No unjustified constitution violation is identified. DEL-015 remains the only
open governance decision and is explicitly non-blocking.

### Post-design gate

| Principle | Assessment |
|---|---|
| I. Modular Monolith and Feature-Owned Boundaries | Pass. The concrete package plan keeps controller, application, domain, persistence, Audit, and shared error responsibilities separated without cross-feature repository access. |
| II. SOLID, KISS, and YAGNI | Pass. The audit contract is one synchronous event/listener pair and the dependency integration is one justified port/adapter. ETag concurrency uses the standard JPA version mechanism. |
| III. Test-Driven Development | Pass. The contract and quickstart map every approved status, precedence rule, rollback guarantee, ETag surface, concurrency case, and regression boundary to observable tests. |
| IV. Security by Design | Pass. The DELETE route authenticates before endpoint logic, endpoint logic validates non-blank `iss`/`sub` before role authorization, client actor headers are absent, and no sensitive values are logged. |
| V. Database Integrity and Versioned Migrations | Pass. Optimistic locking, a single transaction, database constraints, and approved Flyway V3 append-only controls preserve the specified invariants. |
| VI. Human Approval for Significant Decisions | Pass. Approved decisions, the event/Flyway direction, and the overall technical plan are preserved under explicit human approval. |
| VII. Evidence-Based Completion | Pass. Verification is reproducible, explicitly not yet executed, and includes full regression evidence. |

No post-design constitution violation is identified. DEL-015 does not block
implementation.

## Project Structure

### Documentation (this feature)

```text
specs/004-delete-municipality/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    └── openapi.yaml
```

### Source Code (repository root)

```text
src/
├── main/
│   ├── java/com/wilkom/citymanagementapi/
│   │   ├── audit/
│   │   │   ├── application/listener/
│   │   │   ├── domain/
│   │   │   └── infrastructure/persistence/
│   │   ├── municipality/
│   │   │   ├── api/controller/
│   │   │   ├── application/command/
│   │   │   ├── application/exception/
│   │   │   ├── application/service/
│   │   │   ├── domain/
│   │   │   └── infrastructure/persistence/
│   │   ├── infrastructure/api/error/
│   │   └── security/
│   └── resources/db/migration/
│       ├── V2__add_municipality_version.sql
│       └── V3__create_municipality_deletion_audit.sql
└── test/
    └── java/com/wilkom/citymanagementapi/
        ├── audit/application/listener/
        ├── audit/infrastructure/persistence/
        ├── infrastructure/api/error/
        ├── municipality/api/controller/
        ├── municipality/application/service/
        ├── municipality/domain/
        ├── municipality/infrastructure/persistence/
        └── security/
```

**Structure Decision**: Extend the current package-by-feature modular monolith.
Keep controller-bound handling in the existing controller/shared error
infrastructure and all feature business failures in Municipality application
exceptions. Keep the dependency verifier port and deletion command/service in
Municipality; keep the Audit listener, model, and repository in Audit.
Municipality does not access the audit repository. Audit depends only on a
stable deletion event snapshot and does not load a Municipality entity. Tests
mirror only the packages that receive concrete implementations.

## Enterprise Engineering Review

### 1. Architecture and Design

#### API and application flow

1. `MunicipalityController` accepts a DELETE by code with no body.
2. Spring Security requires a valid authenticated JWT for the exact DELETE
   route. To preserve failure precedence, the route is authenticated rather
   than directly ADMIN-matched.
3. Endpoint logic obtains `Jwt` from the security context, validates non-blank
   `iss` and `sub`, and only then checks `ROLE_ADMIN`. Invalid identity maps to
   401 and a valid non-ADMIN maps to 403. No client actor header is accepted.
   This route-specific sequence preserves unrelated JWT behavior on existing
   endpoints.
4. Municipality normalizes and validates the code, then validates
   `Deletion-Reason` as exactly `REGISTERED_BY_MISTAKE`. These failures occur
   before repository access.
5. `MunicipalityDeletionService.delete(...)` starts the PostgreSQL transaction.
   It loads the managed row by normalized code, distinguishes unknown/previously
   deleted records, checks If-Match presence only after existence, then
   validates that exactly one syntactically valid entity-tag was supplied.
   Blank, malformed, wildcard, and multiple values map to 400
   `INVALID_IF_MATCH`. A syntactically valid weak entity-tag passes this stage
   without authorizing deletion.
6. The service asks the replaceable dependency verifier for one outcome.
   Verifier resolution is optional at the deletion boundary so an absent bean
   remains a request-time 503 rather than an unsafe default. `UNAVAILABLE`,
   missing verifier, or verification failure maps to 503;
   `REFERENCED` maps to 409; `UNREFERENCED` permits continuation. No automatic
   retry, cache, or cascade behavior is permitted.
7. Only after dependency availability and referential integrity checks pass,
   the service compares the supplied entity-tag with the current strong
   validator derived from UUID/version. A weak or non-matching entity-tag maps
   to 412 `MUNICIPALITY_VERSION_MISMATCH`. A matching strong entity-tag
   authorizes deletion of the managed versioned row.
8. The service deletes the entity, creates a stable deletion event containing
   the pre-delete identity snapshot, validated actor, reason, and timestamp,
   and publishes it synchronously. The managed entity remains versioned so JPA
   detects a stale delete without retrying it.
9. The Audit `@TransactionalEventListener(phase = BEFORE_COMMIT)` saves and
   flushes the audit row in the existing transaction. Propagated failure rolls
   back both the audit and municipality delete. No `REQUIRES_NEW` transaction
   or `AFTER_COMMIT` handler is permitted. Startup verifies that the mandatory
   listener registration exists.
10. Only after commit can the controller return 204 with no content.
11. If an optimistic-lock failure is thrown, the deletion transaction rolls
    back. Outside that transaction, a separate read checks whether the
    municipality still exists and maps absence to 404 or presence to 412.

#### ETag strategy

DEL-016 is approved. The strategy is:

- Derive a quoted opaque strong validator from the immutable municipality UUID
  and the persisted JPA `@Version` value of type `Long`.
- Do not hash business attributes.
- Use the same function for both individual GET routes. Existing JSON remains
  `{ id, code, name }`; creation responses and paginated list items receive no
  individual ETag.
- During deletion, compare the supplied validator with the current UUID/version
  and delete the managed versioned entity. Use JPA optimistic locking rather
  than a pessimistic lock.

Any representation-changing write increments the version. The UUID protects
against a stale validator matching a later row that reused a business code.
No deletion retry is performed. Optimistic-lock rollback is followed by the
separate existence classification described in the flow above.

#### Dependency simulation

DEL-014 is approved. The design separates a synchronous
`MunicipalityDeletionDependencyVerifier` port from a
`SimulatedMunicipalityDeletionDependencyVerifier` adapter. The adapter accepts
normalized-code-specific outcomes and is explicitly enabled in local/test:

```yaml
municipality:
  deletion:
    dependency-simulator:
      enabled: true
      default-outcome: UNREFERENCED
      outcomes:
        AB1234: UNREFERENCED
        CD5678: REFERENCED
```

`UNREFERENCED` is the default only when simulation is explicitly enabled. A
missing verifier or verification failure maps to 503 and fails closed. A future
approved integration can replace the adapter without changing the service or
public contract. Production logic contains no hardcoded municipality code, and
this is not a new public administration API.

#### Coupling, cohesion, and reuse

- Reuse `Municipality.normalizeCode`, `MunicipalityMapper`, repository lookup,
  JWT decoding, `ApiProblemDetailFactory`, and existing security handlers.
- Do not let Audit query or delete municipality data; its input is the deletion
  event. The audit table intentionally has no foreign key to `municipality`.
- Keep verifier outcomes in Municipality because referential eligibility is a
  Municipality deletion concern; keep audit storage in Audit.
- Avoid a generic event, audit, or dependency framework. The abstraction exists
  only to replace the explicitly temporary verifier.

### 2. Security and Data Protection

- The DELETE route accepts no body and no client-provided actor identifier.
- Issuer and subject come only from the validated JWT `Jwt` principal. Missing
  or blank values produce 401 before role evaluation. The existing global
  issuer validation remains authoritative.
- A validated JWT with missing ADMIN privileges produces 403. Only authenticated
  ADMIN users reach code/reason/existence evaluation.
- `If-Match` is not an authorization credential. Blank, wildcard, malformed,
  and multiple-validator syntax maps to 400 `INVALID_IF_MATCH`; weak and
  non-current values map to 412.
- Store issuer and subject because DEL-005 and DEL-010 require accountability.
  Do not log their values, bearer tokens, raw headers, municipality payloads,
  stack traces, or raw persistence errors in the API response.
- Problem Details preserve the approved stable codes and generic messages.
  Internal and audit failures remain sanitized as `INTERNAL_ERROR`.
- Use exact route matching and preserve deny-by-default behavior. Existing GET
  and POST security is unchanged.

### 3. Impact and Backward Compatibility

| Component | Change | Risk | Mitigation |
|---|---|---|---|
| Municipality controller | Add DELETE-by-code and ETag to two GET responses | Route ambiguity or changed response behavior | Reuse static `/by-code/{code}` prefix; return unchanged JSON; contract and route-scope tests |
| Individual retrieval | Add `ETag` response header | Clients may compare validators | Generate from UUID and `Long` version, return the identical ETag by UUID and code, and keep body unchanged |
| Listing and creation | None; no individual ETag | Accidental broad header addition | Tests assert no ETag on POST 201 and page items/responses |
| Security | DELETE route authenticates, then validates claims and ADMIN role in endpoint flow | Existing role behavior or failure precedence drift | Exact matcher plus ordered endpoint tests; existing registration/retrieval tests remain |
| Error infrastructure | Add feature-specific codes and handlers | Misclassification of existing errors | Reuse equivalent `INVALID_MUNICIPALITY_CODE`, 401/403/404/500 mappings and add deletion-specific mappings only |
| Municipality persistence | Optimistically versioned physical delete | Concurrent update/delete, repeated delete, or stale validator race | JPA `@Version`, UUID in ETag, unique code constraint, separate post-rollback existence check, and concurrency tests |
| Audit feature | New table/listener | Delete succeeds without audit or event listener joins a different transaction | `BEFORE_COMMIT`, same shared transaction, mandatory flush, rollback test |
| Database migration | Municipality version plus audit table, constraints, and append-only controls | Deployment or rollback incompatibility | Ordered additive Flyway migrations and no automatic destructive downgrade |
| Existing consumers | New destructive operation and ETag header | Unexpected client changes | No existing body/status changes; additive public contract |

Historical specifications and prior decision logs are not modified. A current
cumulative API contract will supersede only the implemented public surface,
while historical artifact assertions preserve prior approved behavior.

### 4. Data Integrity and Migration

- `municipality.code` remains the unique business key. Physical deletion releases
  that unique constraint for later registration.
- The municipality entity uses a `@Version Long` field. DELETE operates on the
  managed entity; optimistic locking detects a concurrent change or duplicate
  delete without using a row lock.
- A single outer `@Transactional` boundary covers managed row access, delete, event
  publication, and audit listener persistence. The listener must not suspend or
  start a new transaction.
- The audit row stores an independent snapshot of municipality UUID, code, and
  name. It has no foreign key to `municipality`, so physical deletion cannot
  remove or invalidate it.
- Flyway `V2__add_municipality_version.sql` adds the non-null `bigint version`
  column and initializes existing rows. Every representation-changing write
  remains versioned through the JPA entity.
- Flyway `V3__create_municipality_deletion_audit.sql` adds:
  - UUID primary key;
  - municipality UUID and the deleted normalized code/name;
  - administrator issuer/subject;
  - reason code constrained to `REGISTERED_BY_MISTAKE`;
  - deletion timestamp stored as `timestamp with time zone`;
  - non-null/length constraints consistent with source values;
  - an index on municipality UUID and another on normalized code for audit lookup;
  - database append-only protection that rejects audit-row `UPDATE` and
    `DELETE` unless a separately approved migration explicitly changes the
    retention policy.
- The audit migration is additive and forward-applicable. No historical
  backfill is required because no prior deletion capability existed.
- If deployment must be rolled back, rollback the application before removing
  the additive audit table; the reverse sequence must preserve any audit rows.
  No automatic destructive downgrade migration is part of this plan.
- If audit insertion fails, the outer transaction and physical delete roll back.
  The API returns sanitized 500 and the entity remains available.
- DEL-015 is open. This plan does not add retention cleanup, archival, or
  administrator deletion of audit records.

### 5. Testing Strategy

Use Red-Green-Refactor. Every production behavior first receives a focused
failing test.

#### Unit and slice tests

- ETag generation is deterministic, strong, derived from UUID/version, and
  identical for equivalent UUID/code retrieval.
- Municipality code validation/normalization is reused, with invalid code checked
  before reason, lookup, or dependency access.
- Deletion reason accepts only exact `REGISTERED_BY_MISTAKE`; missing, blank,
  unsupported, and differently cased values map to `INVALID_DELETION_REASON`.
- Strong precondition parsing requires exactly one syntactically valid
  entity-tag. Missing input maps to 428; blank, wildcard, malformed, and
  multiple/comma-separated values map to 400 `INVALID_IF_MATCH`. A weak
  entity-tag remains valid syntax and advances to the strong comparison stage.
- Actor extraction rejects missing/blank issuer or subject and ignores any
  client actor input.
- The verifier maps unreferenced/referenced/unavailable outcomes explicitly.
- The deletion boundary treats an absent verifier and a verifier exception as
  503, while the simulator adapter remains optional outside explicitly enabled
  local/test profiles.
- Failure precedence is unit-tested with multiple simultaneous invalid
  conditions, proving dependency access occurs only after existence and
  precondition syntax checks, and that weak or non-matching ETags are not
  compared until dependency availability and referential integrity have passed.
  This includes weak ETag plus unavailable dependencies returning 503 and weak
  ETag plus an existing reference returning 409.

#### API and security tests

- ADMIN success returns 204 with no response body and an eligible simulator
  outcome.
- A missing verifier, verifier exception, and unavailable outcome each produce
  503 and leave the municipality unchanged.
- A weak ETag combined with unavailable dependency verification produces 503,
  while a weak ETag combined with an existing reference produces 409.
- Unauthenticated, invalid token, missing issuer, missing/blank subject, and
  non-ADMIN cases produce 401 or 403 in the approved precedence.
- All approved 400, 404, 409, 412, 428, and 503 cases preserve RFC 9457 shape
  and stable `errorCode`.
- Audit and persistence failures return sanitized 500; verifier failures return
  503.
- The two individual GET routes return identical JSON and ETag. POST 201 and
  pagination return no individual ETag.
- A DELETE body is not accepted as part of the contract and actor-related
  request headers cannot influence the audit identity.
- Exact route scope asserts no DELETE-by-UUID route and preserves existing
  POST/GET routes and authorization.

#### PostgreSQL integration and concurrency tests

- A successful delete physically removes the municipality, excludes it from
  individual retrieval/listing, releases its code for registration, and creates
  exactly one audit row in the same transaction.
- Startup verification fails when the mandatory audit listener is absent.
- Forced audit insert failure rolls back physical deletion and produces 500.
- Direct audit update/delete attempts are rejected by the append-only database
  control.
- Deleting a referenced municipality or with unavailable verification leaves
  both municipality and audit unchanged.
- Two concurrent deletes with the same ETag produce at most one success and
  never two audit rows.
- An optimistic-lock loser is classified in a separate transaction as 404
  after another committed delete or 412 while the municipality still exists.
- A failed optimistic delete is never automatically retried.
- A stale validator cannot delete a row updated between retrieval and delete.
- A deleted code reused by a new UUID cannot be deleted by the old ETag.
- Audit content survives deletion and has no cascading foreign key.

#### Regression and contract

- Keep every existing feature 001/002/003 test passing.
- Assert cumulative contract continuity and verify the feature 004 route/body
 /header/status additions.
- Full prescribed verification: `./mvnw clean test`.
- Testcontainers require a working Docker-compatible runtime; otherwise report
  the verification gap rather than inferring a pass.

### 6. Operational Considerations

- Flyway applies the version migration before the audit migration and before the
  new application version accepts deletes.
- The dependency simulator is explicit local/test configuration. `UNREFERENCED`
  is the default only while simulation is enabled; a missing verifier or
  verification failure produces 503 rather than unsafe deletion.
- Log sanitized business outcomes at existing levels: successful deletion may
  include only internal municipality UUID/code and a non-sensitive audit
  correlation identifier as appropriate. Do not log JWT claims or `If-Match`.
  Log unexpected failure class/type and correlation ID only; no response leakage.
- Optimistic concurrency avoids holding a lock across dependency verification.
  A future network-backed verifier still requires a separately approved timeout
  and failure-mode design; this plan does not authorize that replacement.
- Audit insertion and trigger failures roll back deletion. Monitoring can derive
  500/503 rates from existing HTTP telemetry; no new metric system is planned.
- No new service, queue, secret, or external identity-provider integration is
  required.
- No unapproved latency, throughput, retention, or availability target is
  invented.

### 7. Decisions and Human Approval

| Decision | Rationale | Owner | Status | Reference |
|---|---|---|---|---|
| DEL-001–DEL-006 | Delete by code, physical removal, ADMIN-only, 204/404 contract, atomic audit, and scope evolution are authoritative business intent. | Human approver | APPROVED | [Decision log](../../docs/decisions/004-delete-municipality.md) |
| DEL-007–DEL-013 | Fail-closed dependencies, no cascade, strong If-Match, reason, trusted actor, ETags, amended syntax mapping, error codes, and precedence are authoritative. | Human approver | APPROVED | [Decision log](../../docs/decisions/004-delete-municipality.md) |
| Approved architecture | Modular monolith, Spring domain event, synchronous `BEFORE_COMMIT`, shared PostgreSQL transaction, dedicated Audit, Flyway, and no Kafka/outbox. | Human approver | APPROVED | [Decision log](../../docs/decisions/004-delete-municipality.md) |
| DEL-014 | Verifier port plus local/test normalized-code simulator, explicit enablement, and fail-closed absence/failure. | Human approver | APPROVED | [Research](./research.md) |
| DEL-016 | UUID plus `Long` `@Version` strong ETag, optimistic managed delete, rollback reclassification, and no retry. | Human approver | APPROVED | [Research](./research.md) |
| Audit append-only enforcement | Flyway V3 database constraints and trigger-based rejection of audit-row `UPDATE` and `DELETE`. | Wilson Koffi KOMLAN | APPROVED | [Data model](./data-model.md) |
| DEL-015 | Audit retention, archival, and eventual deletion remain outside this feature. | Governance owner | OPEN / NON-BLOCKING | [Decision log](../../docs/decisions/004-delete-municipality.md) |

**Implementation gate**: The overall technical plan and Flyway V3 append-only
audit enforcement were explicitly approved by Wilson Koffi KOMLAN on
2026-12-26. DEL-015 does not block implementation.

### 8. Verification and Completion Criteria

Expected implementation evidence:

- A focused Red phase demonstrating the new tests fail for the intended missing
  behavior.
- PostgreSQL integration evidence for atomic success, forced audit rollback, code
  reuse, stale ETag, append-only protection, and concurrent delete behavior.
- API/security evidence for every approved status and the complete failure
  precedence.
- Contract evidence that DELETE-by-code has no body, individual GETs expose
  equivalent strong ETags, and POST/listing remain unchanged.
- Regression evidence that all pre-feature tests pass.
- A successful `./mvnw clean test` run, with exact command output recorded.

Known remaining risks:

- DEL-015 remains open and non-blocking.
- All representation-changing writes must remain routed through the versioned
  JPA entity; tests enforce ETag invalidation.
- Audit retention remains unresolved, but the feature does not silently define a
  retention policy.
- A future remote dependency integration requires a separate timeout and
  failure-mode design review; the approved initial verifier is local/test only.

No completion claim is made during planning.

## Complexity Tracking

No constitution violations require justification. The transaction, event, and
audit boundary are required by approved architectural direction rather than
introduced as optional complexity.
