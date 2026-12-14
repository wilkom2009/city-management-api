# Technical Implementation Plan - Municipality Code Retrieval

## Metadata

- Status: Approved
- Source specification: [Municipalities specification](municipalities-draft.md)
- Related change requests:
  - [CR-MUN-002 - Municipality Code Length Evolution](changes/CR-MUN-002.md)
- Related ADRs:
  - [ADR 001 - Application Architecture](../adr/001-application-architecture.md)
  - [ADR 002 - Database Strategy](../adr/002-database-strategy.md)
  - [ADR 003 - Cloud Deployment Strategy](../adr/003-cloud-deployment-strategy.md)

## 1. Objective and Scope

- Objective: Add `GET /api/v1/municipalities/by-code/{code}` without changing the existing create or UUID-based retrieve operations.
- In scope:
  - Trim and normalize a code before lookup.
  - Apply the established 6-to-10-character ASCII-alphanumeric domain rules.
  - Reuse the existing municipality result and HTTP response representations.
  - Return `200` for an existing code, `400` for invalid input, and `404` for an unknown valid code.
  - Apply the existing centralized RFC 9457 error handling.
  - Cover `ADMIN` and `READER` authorization through the pending T08 security implementation.
- Out of scope:
  - Schema or migration changes.
  - New dependencies or architectural abstractions.
  - Municipality updates, deletion, listing, filtering or pagination.
  - Identity-provider selection and internal user management.
  - Unresolved T08 JWT issuer, JWKS endpoint and authority-claim configuration.
  - Production HTTPS verification, assigned to T10.

## 2. Current State and Prerequisites

- Verified current state:
  - Spring Boot `4.2.0` and Java `21` are configured in [pom.xml](../../pom.xml).
  - The municipality domain accepts normalized codes from 6 through 10 ASCII alphanumeric characters.
  - JPA stores normalized codes in `VARCHAR(10)` with a 6-to-10 format constraint and case-insensitive uniqueness.
  - Flyway V1 and V2 migrations are present.
  - The municipality controller exposes create and UUID retrieval.
  - The application service exposes UUID retrieval.
  - The repository uses `JpaRepository` and does not currently define a code lookup.
  - The centralized exception handler maps domain validation and unknown municipalities.
  - No Spring Security configuration or code-retrieval tests are currently present.
- Technical prerequisites:
  - A PostgreSQL-compatible test environment or Testcontainers runtime for persistence verification.
  - T08 must be completed or explicitly superseded before executable authorization verification.
  - Existing Maven dependencies are sufficient; no new dependencies are planned.
- Blocking issues:
  - T08 is Pending because JWT issuer, JWKS endpoint, authority-claim mapping and stable security `401`/`403` behavior remain unresolved.
  - T10 remains Pending because production HTTPS configuration and ECS connectivity verification are unresolved.
  - The project has no approved identity provider.

## 3. Impacted and Reusable Components

| Component                                                                                                                                                    | Action                                                                          | Evidence                                                                                  |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| [Municipality.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java)                                                  | Reuse and expose its existing code normalization/validation behavior for lookup | Code normalization, length validation and ASCII checks already exist in the domain record |
| [MunicipalityRepository.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRepository.java)          | Add one exact code lookup derived from the existing JPA repository              | The normalized code is already stored in the `code` column and is unique                  |
| [MunicipalityService.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityService.java)                       | Add code-based coordination beside UUID retrieval                               | Existing service owns application lookup coordination and entity-to-result mapping        |
| [MunicipalityController.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java)                      | Add the approved static code-retrieval route and reuse response mapping         | Existing controller owns municipality HTTP operations and result-to-response conversion   |
| [MunicipalityResult.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/application/result/MunicipalityResult.java)                          | Reuse                                                                           | Same result fields are required for code retrieval                                        |
| [MunicipalityResponse.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/api/response/MunicipalityResponse.java)                            | Reuse                                                                           | Same `id`, `code` and `name` response contract is required                                |
| [MunicipalityNotFoundException.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/MunicipalityNotFoundException.java) | Reuse with lookup context as needed                                             | Existing centralized mapping produces `404 MUNICIPALITY_NOT_FOUND`                        |
| [MunicipalityValidationException.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/domain/exception/MunicipalityValidationException.java)  | Reuse                                                                           | Existing centralized mapping produces `400 VALIDATION_ERROR`                              |
| [GlobalRestExceptionHandler.java](../../src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandler.java)                 | Reuse without taxonomy changes                                                  | It already maps validation and not-found failures                                         |
| [MunicipalityEntity.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityEntity.java)                  | Reuse                                                                           | No schema or mapping change is required                                                   |

## 4. Proposed Technical Design

- Architecture:
  - Preserve package-by-feature, HTTP/application/domain/persistence separation.
  - Keep code normalization and validation in the municipality domain.
  - Keep repository lookup, lookup coordination and HTTP adaptation in their existing responsibility layers.
  - Do not add interfaces or dedicated lookup abstractions solely for this operation.
- Component responsibilities:
  - The controller accepts `GET /api/v1/municipalities/by-code/{code}`, invokes code lookup and maps the existing application result to `MunicipalityResponse`.
  - The application service applies read-only transaction semantics, invokes existing code validation/normalization, queries by normalized code and maps found entities to `MunicipalityResult`.
  - The domain exposes or provides the existing code validation/normalization behavior to creation and lookup through the same implementation.
  - The Spring Data repository provides exact lookup against the normalized, unique code column.
  - The shared exception handler maps invalid codes to `400`, unknown codes to `404`, and unexpected failures to `500`.
- Data model:
  - Reuse the existing `municipalities.code` column.
  - Do not alter the Flyway V1/V2 migration history.
  - Look up only normalized uppercase codes.
- API contract:
  - `GET /api/v1/municipalities/by-code/{code}`
  - Successful response: `200 OK` with `id`, `code` and `name`.
  - Invalid but successfully routed/decoded code: `400 Bad Request` with `VALIDATION_ERROR`.
  - Valid unknown code: `404 Not Found` with `MUNICIPALITY_NOT_FOUND`.
- Security:
  - Keep T08 as the pending security implementation dependency.
  - The operation must require authentication.
  - `ADMIN` and `READER` authorities must be allowed.
  - Other authorities must be denied.
  - Missing/invalid and insufficient-authority responses must remain RFC 9457.
  - Keep `REQ-MUN-038` production HTTPS verification under T10, not T08.

## 5. Requirements Mapping

| Requirement ID                          | Proposed Component                                                                  |
| --------------------------------------- | ----------------------------------------------------------------------------------- |
| REQ-MUN-003 to REQ-MUN-007              | Domain code normalization/validation and existing normalized persistence constraint |
| REQ-MUN-040                             | Application service and repository code lookup                                      |
| REQ-MUN-041                             | Municipality controller static code-retrieval route                                 |
| REQ-MUN-042                             | Domain code normalization/validation reused before repository lookup                |
| REQ-MUN-043                             | Existing application result and HTTP response mapping                               |
| REQ-MUN-022, REQ-MUN-026 to REQ-MUN-028 | Centralized RFC 9457 validation/not-found/internal-error handling                   |
| REQ-MUN-044                             | Domain validation after successful route and path-value decoding                    |
| REQ-MUN-045                             | Application lookup not-found mapping                                                |
| REQ-MUN-032 to REQ-MUN-036              | T08 security configuration and authorization                                        |
| REQ-MUN-039                             | Security integration verification                                                   |
| AC-MUN-015                              | Controller, domain normalization and repository lookup                              |
| AC-MUN-016                              | Domain validation and centralized `400` handling                                    |
| AC-MUN-017                              | Application not-found mapping                                                       |
| AC-MUN-018                              | T08 authentication and authorization behavior                                       |

## 6. Alternatives and Trade-offs

| Option                                                                      | Benefits                                           | Drawbacks                                                                                                         | Recommendation |
| --------------------------------------------------------------------------- | -------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- | -------------- |
| Reuse the domain code normalizer and add an exact Spring Data lookup method | One validation implementation and minimal code     | Requires exposing the existing normalizer or an equally small domain API                                          | Recommended    |
| Add a separate municipality-code domain value object                        | Isolates code invariants into a reusable type      | Adds a new abstraction and mapping work with no demonstrated current need                                         | Reject         |
| Perform lookup with raw SQL or a custom repository implementation           | Allows custom database behavior                    | Duplicates Spring Data behavior and adds unnecessary persistence complexity                                       | Reject         |
| Store an additional lowercase code/search column                            | Could simplify case handling                       | Duplicates state and is unnecessary because normalization and case-insensitive uniqueness are already established | Reject         |
| Resolve code and UUID lookups through one generic lookup abstraction        | Potentially reduces duplicated lookup coordination | No current reuse evidence and would obscure two different identifiers                                             | Reject         |
| Use an application-level pre-check before repository lookup                 | Human-readable lookup flow                         | Cannot replace database uniqueness and does not improve exact code lookup                                         | Reject         |

## 7. Risks and Assumptions

| Item                                | Type                      | Impact                                                                                     | Proposed Resolution                                                                                   |
| ----------------------------------- | ------------------------- | ------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------- |
| T08 remains Pending                 | Confirmed dependency      | Authorization behavior cannot be executable until T08 is resolved                          | Keep T08 pending; do not infer issuer, JWKS or authority claims                                       |
| Path routing and decoding behavior  | Framework boundary        | Malformed routing or decoding must not be incorrectly reported as `VALIDATION_ERROR`       | Follow existing Spring framework handling; only domain-rejected decoded values use `VALIDATION_ERROR` |
| Encoded path whitespace             | HTTP assumption           | Surrounding whitespace may reach the domain differently depending on client encoding       | Verify decoded 6-to-10-character values with encoded-whitespace cases and rely on framework decoding  |
| Code normalizer drift               | Implementation risk       | Creation and lookup could accept different code forms                                      | Route both creation and lookup through the same domain code-validation/normalization behavior         |
| Database index/lookup differences   | PostgreSQL risk           | Exact uppercase lookup could accidentally become case-sensitive or miss normalized records | Test lowercase, mixed-case and whitespace-normalized lookup against PostgreSQL                        |
| Not-found exception context         | Non-sensitive detail risk | Lookup exception details must not expose technical details                                 | Preserve centralized 404 response and protected server logging only                                   |
| Static route and UUID route overlap | Routing risk              | The static code route could conflict with `/{id}` or UUID conversion                       | Verify the static `/by-code/{code}` route and existing `/{id}` route through HTTP tests               |
| External fixed-width code consumers | Compatibility assumption  | 7-to-10-character codes can exceed existing client assumptions                             | Defer consumer verification because no consumer inventory was supplied                                |

## 8. Verification Strategy

| Requirement ID                                      | Verification Method                                                                                                                                                    |
| --------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| REQ-MUN-040 to REQ-MUN-043                          | Controller, application and PostgreSQL tests for successful code lookup and response shape                                                                             |
| AC-MUN-015                                          | Test surrounding whitespace, lowercase and mixed-case code normalization and `200` response                                                                            |
| REQ-MUN-003, REQ-MUN-042, AC-MUN-016                | Parameterized HTTP/domain tests for lengths 6 through 10 and rejection at 5 and 11                                                                                     |
| Invalid code characters                             | Test internal whitespace and special-character values that reach domain validation                                                                                     |
| REQ-MUN-045, AC-MUN-017                             | Test valid unknown codes for `404 MUNICIPALITY_NOT_FOUND`                                                                                                              |
| REQ-MUN-022 and REQ-MUN-044                         | Verify invalid input as RFC 9457 `400 VALIDATION_ERROR`                                                                                                                |
| REQ-MUN-026 to REQ-MUN-028                          | Verify centralized Problem Details and non-disclosing unexpected errors                                                                                                |
| REQ-MUN-032 to REQ-MUN-037, REQ-MUN-039, AC-MUN-018 | Security integration tests after T08 resolution for missing/invalid JWT, insufficient authority, `ADMIN` and `READER`                                                  |
| Existing creation behavior                          | Regression tests for `POST /api/v1/municipalities`, including creation success, code/name normalization, invalid input, duplicate codes and `Location`/response fields |
| Existing UUID retrieval                             | Regression tests for `GET /api/v1/municipalities/{id}`                                                                                                                 |
| REQ-MUN-038                                         | Keep production HTTPS and ECS connectivity verification under T10; do not treat it as a T08 security-configuration requirement                                         |
| Persistence                                         | Test lookup against PostgreSQL or Testcontainers and verify normalized stored codes                                                                                    |
| Full regression                                     | Run focused municipality suites and `./mvnw clean test`                                                                                                                |

Apply Red-Green-Refactor to code-retrieval behavior:

1. Start from one failing observable HTTP or application lookup test.
2. Implement the smallest domain/repository/service/controller change needed.
3. Refactor without changing the approved HTTP or persistence behavior.
4. Re-run focused code-retrieval suites and the relevant full Maven suite.

## 9. Implementation Sequence

1. Establish the failing lookup contract and boundary tests using existing mock and real-domain test patterns.
2. Expose the minimum existing domain code normalization/validation behavior needed for both creation and lookup.
3. Add exact normalized-code lookup to the existing Spring Data repository.
4. Add read-only code lookup coordination to the existing municipality service.
5. Add `GET /api/v1/municipalities/by-code/{code}` to the existing controller.
6. Reuse existing result/response conversion and centralized exception mapping.
7. Add PostgreSQL/Testcontainers coverage for normalized successful and unknown lookups.
8. Add authorization tests in T08/T09 scope once security is approved and implemented.
9. Run focused and full Maven verification with `./mvnw` and report actual results.

No migration or schema change is planned.

## 10. Pending Decisions and Assumptions

Pending decisions:

- JWT issuer, JWKS endpoint and authority-claim mapping remain unresolved under T08.
- Stable `401`/`403` security `errorCode` policy remains unresolved under T08.
- Production HTTPS configuration remains unresolved under T10.
- External fixed-width municipality-code consumers remain unknown.

Assumptions:

- The approved functional specification is authoritative and code retrieval is limited to the exact static route defined there.
- A normalized uppercase code lookup against the existing unique code column is sufficient.
- No schema evolution is needed because V2 already supports 6-to-10-character normalized codes.
- Spring Framework path routing and decoding will govern malformed routes and path-variable decoding; they are not domain validation failures.

## 11. Approval

- Status: Approved
- Approved by: Human approver
- Approval date: 2026-12-13
