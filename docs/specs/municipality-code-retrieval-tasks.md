# Task Decomposition - Municipality Code Retrieval

## Metadata

- Status: Draft
- Source specification: [Municipalities specification](municipalities-draft.md)
- Approved technical plan: [Municipality Code Retrieval technical plan](municipality-code-retrieval-plan.md)
- Related ADRs:
  - [ADR 001 - Application Architecture](../adr/001-application-architecture.md)
  - [ADR 002 - Database Strategy](../adr/002-database-strategy.md)
  - [ADR 003 - Cloud Deployment Strategy](../adr/003-cloud-deployment-strategy.md)

## 1. Execution Overview

- Objective:
  Produce ordered, verifiable tasks that add municipality retrieval by normalized code without changing existing create or UUID retrieval behavior.
- Implementation scope:
  Lookup contract tests, reuse of existing domain normalization, exact Spring Data lookup, application service coordination, static REST route, PostgreSQL verification, regression verification and security authorization verification after T08 is resolved.
- Prerequisites:
  Approved municipality specification and code-retrieval technical plan; Java 21; Maven; Docker for PostgreSQL Testcontainers; T08 for executable authorization verification.
- Execution strategy:
  Start with failing observable lookup tests, implement the smallest domain/repository/service/controller changes, and finish with PostgreSQL and feature-level verification. Apply Red-Green-Refactor to each behavior.

  No migration or schema change is planned. T08 remains an explicit pending security dependency. Tasks that do not require T08 are executable; security tasks are blocked until T08 is approved and implemented.

## 2. Task Summary

| ID | Task | Dependencies | Status | Execution class |
|----|------|--------------|--------|-----------------|
| CR-T01 | Establish failing code-retrieval contract tests | None | Pending | Executable |
| CR-T02 | Add exact normalized-code repository lookup | CR-T01 | Pending | Executable |
| CR-T03 | Add domain and service code lookup coordination | CR-T01, CR-T02 | Pending | Executable |
| CR-T04 | Add the static code-retrieval HTTP route | CR-T03 | Pending | Executable |
| CR-T05 | Verify normalized PostgreSQL code lookup | CR-T02, CR-T03 | Pending | Executable |
| T08 | Configure JWT authentication and role authorization | Approved T08 security decisions | Pending | Blocked |
| CR-T06 | Verify code-retrieval authorization | CR-T04, T08 | Pending | Blocked |
| CR-T07 | Complete code-retrieval regression verification | CR-T04, CR-T05, T08 | Pending | Blocked |
| T10 | Verify production HTTPS and ECS connectivity | CR-T07 | Pending | Blocked |

## 3. Task Definitions

### CR-T01 - Establish failing code-retrieval contract tests

- Status: Pending
- Dependencies: None
- Required context:
  [municipality-code-retrieval-plan.md](municipality-code-retrieval-plan.md),
  [municipalities-draft.md](municipalities-draft.md),
  [Municipality.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java),
  [MunicipalityControllerTest.java](../../src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityControllerTest.java),
  [MunicipalityServiceTest.java](../../src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityServiceTest.java)
- Requirement references:
  REQ-MUN-040 to REQ-MUN-045,
  AC-MUN-015 to AC-MUN-017

#### Objective

Create the smallest failing observable tests for successful, invalid and unknown code lookup before implementation.

#### Scope

Add controller and application tests using existing test patterns. Cover normalized lookup success, valid-length boundaries, invalid characters, unknown valid codes, response shape and existing centralized error mappings.

Exclude security test execution and production configuration.

#### Constraints

- Use existing mock and real-domain test patterns.
- Verify observable behavior instead of implementation details.
- Test successfully routed and decoded values separately from framework routing or path-decoding failures.
- Do not change existing UUID retrieval or create behavior.
- Run the focused test suite and confirm the new behavior is Red before implementation.

#### Acceptance Criteria

- [ ] A focused test demonstrates `GET /api/v1/municipalities/by-code/{code}` is not yet implemented.
- [ ] Parameterized tests cover 6 through 10 accepted code lengths and 5 and 11 rejected lengths.
- [ ] Tests cover internal whitespace and special characters that reach domain validation.
- [ ] Tests establish `200` with `id`, `code` and `name` for a normalized existing code.
- [ ] Tests establish `400 VALIDATION_ERROR` for an invalid decoded code and `404 MUNICIPALITY_NOT_FOUND` for an unknown valid code.
- [ ] Route or path-variable decoding failures are not asserted as municipality domain validation failures.
- [ ] The Red result is recorded without weakening existing assertions.

#### Verification

- Run the focused municipality controller and service tests.
- Run `./mvnw -Dtest=MunicipalityControllerTest,MunicipalityServiceTest test`.
- Report the actual failing tests and reason.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### CR-T02 - Add exact normalized-code repository lookup

- Status: Pending
- Dependencies: CR-T01
- Required context:
  [MunicipalityRepository.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRepository.java),
  [MunicipalityEntity.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityEntity.java),
  [MunicipalityPersistenceTest.java](../../src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityPersistenceTest.java)
- Requirement references:
  REQ-MUN-040,
  REQ-MUN-042,
  REQ-MUN-045

#### Objective

Add one exact Spring Data lookup method for a normalized uppercase municipality code.

#### Scope

Add a minimal repository method such as `findByCode(String code)` and persistence tests for exact normalized lookup.

Exclude schema, migration, custom repository implementations, search columns and generic lookup abstractions.

#### Constraints

- Reuse `JpaRepository`.
- The lookup value must already be normalized uppercase.
- Do not alter Flyway V1 or V2 migrations.
- Preserve the existing unique code column and database constraints.
- Apply Red-Green-Refactor around the repository behavior.

#### Acceptance Criteria

- [ ] The repository exposes exact lookup by the normalized `code` column.
- [ ] A PostgreSQL-backed test finds a stored normalized code.
- [ ] A lookup for an absent normalized code returns empty.
- [ ] No schema or migration file changes are made.

#### Verification

- Run focused persistence tests.
- Run `./mvnw -Dtest=MunicipalityPersistenceTest test`.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### CR-T03 - Add domain and service code lookup coordination

- Status: Pending
- Dependencies: CR-T01, CR-T02
- Required context:
  [Municipality.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java),
  [MunicipalityService.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityService.java),
  [MunicipalityNotFoundException.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/MunicipalityNotFoundException.java)
- Requirement references:
  REQ-MUN-003 to REQ-MUN-007,
  REQ-MUN-040,
  REQ-MUN-042,
  REQ-MUN-043,
  REQ-MUN-045,
  AC-MUN-015,
  AC-MUN-017

#### Objective

Reuse existing domain code normalization and validation for lookup, then coordinate exact repository lookup in the municipality application service.

#### Scope

Expose or reuse the minimum existing domain code normalizer, add a read-only service lookup method and map found entities to `MunicipalityResult`.

Exclude a new code value-object abstraction and generic lookup abstraction.

#### Constraints

- Keep normalization and validation in the municipality domain.
- Keep repository lookup and application coordination in their existing responsibility layers.
- Use read-only transaction semantics.
- Preserve UUID retrieval behavior.
- Map valid unknown codes to `MunicipalityNotFoundException`.

#### Acceptance Criteria

- [ ] Lookup trim and uppercase behavior matches creation behavior.
- [ ] Lowercase and whitespace-padded code lookup succeeds after normalization.
- [ ] Invalid decoded codes cause `MunicipalityValidationException` through the existing domain behavior.
- [ ] Valid unknown codes cause `MunicipalityNotFoundException`.
- [ ] The existing result representation is returned unchanged for success.
- [ ] `MunicipalityServiceTest` passes for normalized success and unknown code cases.

#### Verification

- Run `./mvnw -Dtest=MunicipalityServiceTest,MunicipalityTest test`.
- Verify no create or UUID retrieval regression.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### CR-T04 - Add the static code-retrieval HTTP route

- Status: Pending
- Dependencies: CR-T03
- Required context:
  [MunicipalityController.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java),
  [MunicipalityResponse.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/api/response/MunicipalityResponse.java),
  [GlobalRestExceptionHandler.java](../../src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandler.java)
- Requirement references:
  REQ-MUN-041,
  REQ-MUN-043,
  REQ-MUN-044,
  REQ-MUN-045,
  AC-MUN-015 to AC-MUN-017

#### Objective

Add `GET /api/v1/municipalities/by-code/{code}` and reuse existing result-to-response and exception mappings.

#### Scope

Add the static controller route and its unit/MockMvc tests. Reuse existing `MunicipalityResponse` and centralized Problem Details handling.

Exclude security configuration, schema changes and route design changes.

#### Constraints

- Add only the approved static route.
- Reuse existing response mapping.
- Do not introduce taxonomy changes.
- Preserve framework handling for route or path-variable decoding failures.
- Only domain-rejected successfully decoded values must return `400 VALIDATION_ERROR`.

#### Acceptance Criteria

- [ ] The static route is reachable and does not conflict incorrectly with `/{id}` behavior.
- [ ] Success returns `200` with `id`, `code` and `name`.
- [ ] Invalid successfully decoded codes return RFC 9457 `400 VALIDATION_ERROR`.
- [ ] Unknown valid codes return RFC 9457 `404 MUNICIPALITY_NOT_FOUND`.
- [ ] Unexpected lookup failures retain the existing non-disclosing `500` behavior.
- [ ] Existing create and UUID retrieval HTTP tests remain green.

#### Verification

- Run `./mvnw -Dtest=MunicipalityControllerTest,GlobalRestExceptionHandlerTest test`.
- Verify the static route and `/{id}` route through focused HTTP tests.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### CR-T05 - Verify normalized PostgreSQL code lookup

- Status: Pending
- Dependencies: CR-T02, CR-T03
- Required context:
  [MunicipalityPersistenceTest.java](../../src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityPersistenceTest.java),
  [PostgresTestSupport.java](../../src/test/java/com/wilkom/citymanagementapi/support/PostgresTestSupport.java),
  [MunicipalityRepository.java](../../src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRepository.java)
- Requirement references:
  REQ-MUN-040,
  REQ-MUN-042,
  REQ-MUN-045,
  AC-MUN-015,
  AC-MUN-017

#### Objective

Verify code lookup against PostgreSQL using the normalized stored code column.

#### Scope

Add PostgreSQL/Testcontainers coverage for successful lowercase/mixed-case lookup inputs, surrounding whitespace and unknown normalized codes.

Exclude security, migrations and infrastructure deployment.

#### Constraints

- Use PostgreSQL or Testcontainers.
- Keep tests deterministic and isolated.
- Verify existing persisted normalization rather than an additional database column.
- Do not alter Flyway migrations.

#### Acceptance Criteria

- [ ] Lowercase and mixed-case lookup inputs resolve the normalized stored code.
- [ ] Surrounding encoded and unencoded whitespace can be exercised according to framework decoding behavior.
- [ ] A valid unknown code resolves to not-found behavior.
- [ ] No migration or schema change is required.
- [ ] PostgreSQL-backed focused tests pass.

#### Verification

- Run `./mvnw -Dtest=MunicipalityPersistenceTest,MunicipalityServiceTest test`.
- Run `./mvnw clean test` after CR-T04 and CR-T05 are green.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### T08 - Configure JWT authentication and role authorization

- Status: Pending
- Dependencies: Approved JWT issuer, JWKS endpoint, authority-claim mapping and stable `401`/`403` security `errorCode` policy
- Required context:
  [Engineering Standards](../ENGINEERING-STANDARDS.md),
  [municipalities-draft.md](municipalities-draft.md),
  [municipalities-tasks.md](municipalities-tasks.md)
- Requirement references:
  REQ-MUN-029 to REQ-MUN-037,
  REQ-MUN-039,
  AC-MUN-018

#### Objective

Implement stateless Spring Security JWT bearer authentication and role authorization for municipality operations.

#### Scope

Resolve and approve identity-provider configuration, configure JWT Resource Server behavior and add deny-by-default authorization.

Production HTTPS verification remains assigned to T10 and is excluded from T08.

#### Constraints

- Do not infer issuer, JWKS endpoint or authority claims.
- Do not select or introduce an identity provider without approval.
- Missing/invalid JWT must remain RFC 9457 `401`.
- Insufficient authority must remain RFC 9457 `403`.
- `ADMIN` and `READER` code lookup behavior must be covered.
- Keep T08 and CR-T06 blocked until approval is explicit.

#### Acceptance Criteria

- [ ] JWT issuer and JWKS configuration are explicitly approved and externalized.
- [ ] Authority claims are explicitly mapped to `ADMIN` and `READER`.
- [ ] Protected municipality operations use authentication and role authorization.
- [ ] Missing and invalid JWT return RFC 9457 `401`.
- [ ] Insufficient authority returns RFC 9457 `403`.
- [ ] The security `401`/`403` `errorCode` policy is verified.
- [ ] `ADMIN` create/retrieve and `READER` retrieve/create-denial behavior passes.

#### Verification

- Run security integration tests after T08 implementation.
- Run `./mvnw clean test`.
- Report any unresolved identity-provider or security-policy decisions.

#### Approval

- Human approval required: Yes
- Human approval is required before this task starts.

#### Execution Record

- Changes:
- Verification results:
- Blockers:
  - JWT issuer is unresolved.
  - JWKS endpoint is unresolved.
  - Authority-claim mapping is unresolved.
  - Stable security `401`/`403` `errorCode` policy is unresolved.
- Remaining work:

### CR-T06 - Verify code-retrieval authorization

- Status: Pending
- Dependencies: CR-T04, T08
- Required context:
  [municipality-code-retrieval-plan.md](municipality-code-retrieval-plan.md),
  [Municipality specification](municipalities-draft.md),
  T08 execution record
- Requirement references:
  REQ-MUN-032 to REQ-MUN-037,
  REQ-MUN-039,
  AC-MUN-018

#### Objective

Verify code retrieval behavior for missing, invalid and insufficient authorization.

#### Scope

Add security integration tests for code lookup. Verify `ADMIN` and `READER` access and denial of other authorities.

Exclude identity-provider selection and production HTTPS verification.

#### Constraints

- Execution is blocked until T08 is approved and implemented.
- Security responses must use RFC 9457.
- Do not weaken or skip failing security tests.
- Preserve deny-by-default behavior.

#### Acceptance Criteria

- [ ] Missing or invalid JWT to code lookup returns `401` RFC 9457.
- [ ] A valid JWT without sufficient authority returns `403` RFC 9457.
- [ ] `ADMIN` can retrieve a municipality by code.
- [ ] `READER` can retrieve a municipality by code.
- [ ] Other authorities are denied.
- [ ] Security `401`/`403` tests use the approved stable `errorCode` policy.

#### Verification

- Run focused security integration tests after T08.
- Run `./mvnw clean test`.

#### Approval

- Human approval required: Yes
- Start requires T08 approval and implementation.

#### Execution Record

- Changes:
- Verification results:
- Blockers:
  - T08 is Pending.
- Remaining work:

### CR-T07 - Complete code-retrieval regression verification

- Status: Pending
- Dependencies: CR-T04, CR-T05, T08
- Required context:
  The code-retrieval plan, specification, T08 execution record and relevant municipality source/test files
- Requirement references:
  REQ-MUN-040 to REQ-MUN-045,
  REQ-MUN-022,
  REQ-MUN-026 to REQ-MUN-028,
  AC-MUN-015 to AC-MUN-018

#### Objective

Complete focused and full regression verification for municipality code retrieval.

#### Scope

Run focused route, service, persistence and security suites, verify existing create and UUID retrieval behavior and run the full Maven suite.

Exclude production HTTPS verification, which remains under T10.

#### Constraints

- Treat T08 as mandatory for executable authorization verification.
- Do not claim security verification if T08 remains unresolved.
- Report actual passed, failed and skipped tests.
- Do not modify existing business expectations to accommodate failures.

#### Acceptance Criteria

- [ ] All CR-T01 through CR-T05 acceptance criteria are satisfied.
- [ ] CR-T06 security acceptance criteria are satisfied.
- [ ] Existing creation and UUID retrieval regression tests remain green.
- [ ] `./mvnw clean test` passes with actual results reported.
- [ ] No migration or schema change is present.
- [ ] T10 production HTTPS scope remains separate and unresolved.

#### Verification

- Run focused municipality suites.
- Run `./mvnw clean test`.
- Report actual test counts and any blocked verification.

#### Approval

- Human approval required: Yes
- Final human approval is required after verification evidence is recorded.

#### Execution Record

- Changes:
- Verification results:
- Blockers:
  - T08 is Pending.
- Remaining work:

### T10 - Verify production HTTPS and ECS connectivity

- Status: Pending
- Dependencies: CR-T07
- Required context:
  [ADR 003 - Cloud Deployment Strategy](../adr/003-cloud-deployment-strategy.md),
  [municipality-code-retrieval-plan.md](municipality-code-retrieval-plan.md)
- Requirement references:
  REQ-MUN-038

#### Objective

Verify production HTTPS configuration and ECS connectivity after deployment configuration exists.

#### Scope

Production deployment TLS and ECS connectivity verification.

#### Constraints

- T10 is outside code-retrieval implementation and remains blocked.
- Do not claim REQ-MUN-038 as implemented solely from T08.

#### Acceptance Criteria

- [ ] Production traffic uses HTTPS.
- [ ] ECS Fargate connectivity is verified.
- [ ] Deployment evidence is recorded.

#### Verification

- Verify ECS and HTTPS configuration and connectivity through the approved deployment process.

#### Approval

- Human approval required: Yes

#### Execution Record

- Changes:
- Verification results:
- Blockers:
  - Production HTTPS configuration remains unresolved.
- Remaining work:

## 4. Pending Decisions and Blockers

- T08 remains Pending:
  - JWT issuer.
  - JWKS endpoint.
  - Authority-claim mapping.
  - Stable `401`/`403` security `errorCode` policy.
- T08 blocks CR-T06 and CR-T07 authorization completion.
- T10 remains Pending and blocks production HTTPS verification.
- Path routing and path-variable decoding behavior remains framework-governed.
- Encoded whitespace and external fixed-width code consumers remain assumptions to verify only within approved scope.

## 5. Final Verification

Executable verification must cover:

- The `GET /api/v1/municipalities/by-code/{code}` route.
- Normalization and domain validation for 6-to-10 ASCII alphanumeric codes.
- `200 OK` response shape for found municipalities.
- `400 VALIDATION_ERROR` for invalid decoded codes.
- `404 MUNICIPALITY_NOT_FOUND` for valid unknown codes.
- PostgreSQL exact lookup against normalized stored codes.
- Existing create and UUID retrieval regressions.
- Centralized RFC 9457 behavior.

Blocked verification requires T08:

- Missing and invalid JWT.
- Insufficient authority.
- `ADMIN` and `READER` code retrieval.
- Stable RFC 9457 security `401`/`403` behavior.

## 6. Approval

- Status: Pending
- Approved by:
- Approval date:
