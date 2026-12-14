# Task Decomposition - Municipality Feature

## Metadata

- Status: Approved
- Source specification: [Municipalities specification](municipalities-draft.md)
- Evolution: [CR-MUN-002](changes/CR-MUN-002.md)
- Approved technical plan: [Municipality technical implementation plan](municipalities-plan.md)
- Related ADRs:
  - [ADR 001 - Application Architecture](../adr/001-application-architecture.md)
  - [ADR 002 - Database Strategy](../adr/002-database-strategy.md)
  - [ADR 003 - Cloud Deployment Strategy](../adr/003-cloud-deployment-strategy.md)

## 1. Execution Overview

- Objective:
  Produce ordered, verifiable tasks that implement municipality creation and retrieval.
- Implementation scope:
  Maven and test prerequisites, PostgreSQL persistence, Flyway schema, municipality domain and application behavior, REST operations, RFC 9457 errors, JWT authorization, integration verification and production HTTPS verification.
- Prerequisites:
  Approved municipality specification and technical plan; Java 21; Maven; Docker for PostgreSQL Testcontainers; container runtime where Testcontainers is executed.
- Execution strategy:
  Start with baseline build and infrastructure, then implement domain behavior by TDD, add persistence, centralize RFC 9457 errors, add REST adapters, configure security and finish with feature-level integration and deployment verification.
  CR-MUN-002 evolution T11 must execute before T09. T09 must not begin final integration verification until T11 has completed or the evolved-code scope is explicitly blocked.
  Apply Red-Green-Refactor to every implementation behavior. A task must leave `mvn clean test` green unless its acceptance criteria are blocked by an unresolved decision.

## 2. Task Summary

| ID  | Task                                                                       | Dependencies  | Status  |
| --- | -------------------------------------------------------------------------- | ------------- | ------- |
| T01 | Establish the Java/Maven baseline and required dependencies                | None          | Done    |
| T02 | Configure PostgreSQL Testcontainers and environment properties             | T01           | Done |
| T03 | Create the municipality Flyway schema and JPA persistence model            | T02           | Done |
| T04 | Implement and test municipality domain validation                          | T01           | Done        |
| T05 | Implement municipality persistence operations and application coordination | T03, T04      | Done |
| T07 | Implement centralized RFC 9457 municipality error handling                 | T05           | Done |
| T06 | Implement municipality REST create and retrieve contracts                  | T05, T07      | Done |
| T08 | Configure JWT authentication and role authorization                        | T01, T06, T07 | Pending |
| T11 | Apply and verify the CR-MUN-002 municipality code evolution                | T03, T04, T05, T06 | Done |
| T09 | Complete municipality integration and security verification                | T06, T07, T08, T11 | Pending |
| T10 | Verify production HTTPS configuration and ECS connectivity                 | T09           | Pending |

## 3. Task Definitions

### T01 - Establish the Java/Maven baseline and required dependencies

- Status: Done
- Dependencies: None
- Required context:
  [pom.xml](../../pom.xml),
  [municipalities-plan.md](municipalities-plan.md),
  [ADR 002 - Database Strategy](../adr/002-database-strategy.md),
  [Engineering Standards](../ENGINEERING-STANDARDS.md)
- Requirement references:
  Technical plan sections 2, 3 and 8

#### Objective

Establish a reproducible Java 21 Maven build and add only the dependencies required by the approved municipality implementation.

#### Scope

Includes verification of Java 21 and Spring Boot 4.2.0, repair or restoration of Maven wrapper configuration if required, and dependency changes for JPA, PostgreSQL, Flyway, Spring Security OAuth2 Resource Server and PostgreSQL Testcontainers testing.

Excludes implementation behavior and identity-provider configuration.

#### Constraints

- Use Java 21 and the resolved Spring Boot parent.
- Do not add unsupported or speculative dependencies.
- Preserve constructor injection and existing project structure.
- Externalize environment-specific configuration.
- Leave the baseline Spring application test and `mvn clean test` green before this task is complete.

#### Acceptance Criteria

- [x] `mvn clean test` succeeds with Java 21.
- [x] The Maven wrapper is usable if the approved repository workflow is to use it.
- [x] JPA, PostgreSQL, Flyway, Spring Security OAuth2 Resource Server and Testcontainers dependencies are present only where required.
- [x] H2 and other no-longer-required dependencies are removed when they are no longer used.
- [x] The baseline Spring application test remains green.
- [x] `mvn clean test` succeeds before work proceeds to T02.

#### Verification

- Run `java -version`.
- Run `mvn clean test`.
- Run `mvn dependency:tree` and inspect the resolved feature dependencies.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
  - Verified Java 21.0.11 and Spring Boot 4.2.0.
  - Restored the Maven wrapper configuration for Maven 3.9.11.
  - Removed the H2 console starter and H2 runtime dependency.
  - Added JPA, OAuth2 Resource Server, PostgreSQL, Flyway, PostgreSQL Testcontainers, and JUnit Testcontainers dependencies.
  - Externalized datasource URL and credentials through environment variables.
  - Isolated the baseline context test from datasource, Hibernate, and Flyway auto-configuration.
- Verification results:
  - `java -version`: Java 21.0.11.
  - `./mvnw -v`: Maven wrapper resolves Maven 3.9.11 successfully.
  - `./mvnw clean test`: BUILD SUCCESS; 1 test passed.
  - `./mvnw dependency:tree`: confirmed JPA, OAuth2 Resource Server, PostgreSQL, Flyway, and Testcontainers modules; H2 is absent.
- Blockers:
  - Resolved: the Maven wrapper properties file was missing and has been restored.
  - Resolved: the baseline Spring test required temporary isolation from datasource, Hibernate, and Flyway auto-configuration.
  - None remain open for T01.
- Remaining work:
  - T02: configure PostgreSQL Testcontainers and environment properties.
  - T02: replace the temporary baseline test exclusions for datasource, Hibernate, and Flyway auto-configuration with PostgreSQL-backed test configuration.

### T02 - Configure PostgreSQL Testcontainers and environment properties

- Status: Done
- Dependencies: T01
- Required context:
  [ADR 002 - Database Strategy](../adr/002-database-strategy.md),
  [municipalities-plan.md](municipalities-plan.md),
  [application.yaml](../../src/main/resources/application.yaml)
- Requirement references:
  REQ-MUN-007, REQ-MUN-015

#### Objective

Provide isolated PostgreSQL integration-test infrastructure and an explicit datasource configuration boundary.

#### Scope

Includes Testcontainers PostgreSQL configuration, test datasource setup and Spring profile/property conventions. Excludes production secret values and identity-provider selection.

#### Constraints

- Tests must not depend on an uncontrolled external database.
- Do not commit credentials or sensitive values.
- Use PostgreSQL semantics for uniqueness and migration verification.
- Environment-specific datasource and JWT property conventions remain subject to the approved plan's pending decision.
- Apply Red-Green-Refactor to the Testcontainers and datasource smoke test.
- Keep `mvn clean test` green after T02 so T03 can start from a working build.

#### Acceptance Criteria

- [x] A PostgreSQL Testcontainers-backed test starts successfully when Docker is available.
- [x] Test datasource settings do not require a developer-local PostgreSQL instance.
- [x] Application datasource configuration is externalized and profile-compatible.
- [x] No actual credentials or secrets are committed.
- [x] `mvn clean test` remains green after PostgreSQL test infrastructure is added.

#### Verification

- Run a focused PostgreSQL Testcontainers smoke test.
- Run `mvn clean test`.

#### Approval

- Human approval required: Yes
  - Approved: preserve `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` as the datasource configuration convention.
  - Required before finalizing environment-property naming if no project convention is already accepted.

#### Execution Record
- Changes:
  - Reused `CityManagementApiApplicationTests` as the PostgreSQL-backed Spring context smoke test.
  - Added one static PostgreSQL 16 Alpine Testcontainers container.
  - Registered the container JDBC URL and generated test credentials through `DynamicPropertySource`.
  - Removed the temporary datasource, Hibernate and Flyway auto-configuration exclusions.
- Verification results:
  - `./mvnw clean test`: BUILD SUCCESS; 25 tests passed, including the PostgreSQL context smoke test.
  - PostgreSQL 16.16 started through Testcontainers and the Spring/Hikari/JPA context connected successfully.
  - Docker Desktop was available and the PostgreSQL container was started on a dynamically assigned JDBC port.
- Blockers:
  - None remain open for T02.
- Remaining work:
  - T03: create the municipality Flyway schema and JPA persistence model.

### T03 - Create the municipality Flyway schema and JPA persistence model

- Status: Done
- Dependencies: T02
- Required context:
  [ADR 002 - Database Strategy](../adr/002-database-strategy.md),
  [municipalities-plan.md](municipalities-plan.md),
  [Municipality specification](municipalities-draft.md)
- Requirement references:
  REQ-MUN-007, REQ-MUN-009 to REQ-MUN-015

#### Objective

Create the versioned PostgreSQL municipality schema and a persistence representation that stores normalized codes and trimmed names.

#### Scope

Includes Flyway migration, municipality JPA entity or persistence representation, immutable UUID mapping, normalized-code uniqueness constraint and database name/code length constraints.

Excludes HTTP and application coordination.

#### Constraints

- Use PostgreSQL and Spring Data JPA.
- Database uniqueness must protect concurrent creation.
- Keep persistence concerns separate from HTTP DTOs.
- Preserve municipality name letter case and allow duplicate names.
- Apply Red-Green-Refactor to the migration and persistence mapping tests.
- Preserve a green build after T03.

#### Acceptance Criteria

- [x] Flyway creates the municipality table reproducibly.
- [x] `id` is stored as an immutable UUID.
- [x] `code` is stored as a normalized uppercase value with a database uniqueness constraint.
- [x] Database constraints support the approved code and name boundaries, including municipality names up to 150 characters.
- [x] Persistence tests verify a 150-character name is stored and a 151-character name is rejected consistently with domain validation.
- [x] The migration applies successfully against PostgreSQL Testcontainers.
- [x] `mvn clean test` remains green after the migration and persistence model are added.

#### Verification

- Run Flyway migration against PostgreSQL Testcontainers.
- Add focused persistence mapping tests and verify normalized values.
- Run `mvn clean test`.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
  - Added `V1__create_municipality.sql` with the municipality table, immutable UUID primary key, uppercase code format, unique code constraint and name length constraint.
  - Added `MunicipalityEntity` as the JPA persistence representation with normalized code and trimmed name mapping.
  - Added a Flyway configuration bean for schema migration startup and PostgreSQL persistence tests.
  - Subsequent standards correction removed the custom Flyway bean after verifying `flyway-core` and `flyway-database-postgresql`; Spring Boot Flyway auto-configuration now owns migration startup.
- Verification results:
  - RED: `./mvnw -Dtest=MunicipalityPersistenceTest test` initially failed because `MunicipalityEntity` did not exist.
  - GREEN: focused persistence tests passed 4 tests against PostgreSQL 16.16 Testcontainers.
  - `./mvnw clean test` passed 29 tests with no failures.
- Blockers:
  - None remain open for T03.
- Remaining work:
  - T05 can now implement municipality persistence operations and application coordination.

### T04 - Implement and test municipality domain validation

- Status: Done
- Dependencies: T01
- Required context:
  [Business Rules](../BUSINESS-RULES.md),
  [Municipality specification](municipalities-draft.md),
  [municipalities-plan.md](municipalities-plan.md)
- Requirement references:
  REQ-MUN-002 to REQ-MUN-014

#### Objective

Implement municipality code and name invariants in the domain representation using TDD.

#### Scope

Includes mandatory and null handling, code trimming and uppercase normalization, name trimming and 2-150 character validation, approved Unicode name characters and name case preservation.

**Historical CR-MUN-002 note:** The exact-six ASCII-alphanumeric-code contract below was the accepted T04 implementation contract and remains part of the completed historical execution record. It is superseded by [CR-MUN-002](changes/CR-MUN-002.md) and T11, which evolve accepted code lengths to 6 through 10 characters.

Excludes JPA mapping and HTTP transport.

#### Constraints

- Apply Red-Green-Refactor.
- Verify behavior through observable domain outcomes, not implementation details.
- Duplicate names must remain allowed.
- No UUID should be generated outside creation logic.

#### Acceptance Criteria

- [x] Valid code and name values normalize and preserve the approved data.
- [x] Missing, null and malformed code/name values are rejected.
- [x] **Historical contract, superseded by CR-MUN-002 and T11:** Codes contain exactly six ASCII alphanumeric characters after trimming.
- [x] Names contain 2-150 characters after trimming and only approved characters.
- [x] A 150-character name is accepted and a 151-character name is rejected.
- [x] Mixed-case names preserve letter case.
- [x] Duplicate names are accepted.
- [x] Boundary and character-set tests are deterministic.

#### Verification

- Run focused domain tests.
- Run `mvn clean test`.

#### Approval

- Human approval required: No

#### Execution Record
- Changes:
  - Added focused TDD domain tests in `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityTest.java`.
  - Added the municipality domain representation in `src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java`.
  - Implemented code trimming and uppercase normalization, exact ASCII alphanumeric code validation, name trimming and length validation, approved Unicode letter and punctuation validation, and duplicate-name independence.
- Verification results:
  - RED established on 2026-12-08: `./mvnw -Dtest=MunicipalityTest test` failed because the `Municipality` domain type does not exist.
  - GREEN on 2026-12-08: `./mvnw -Dtest=MunicipalityTest test` passed 24 tests.
  - `./mvnw clean test` passed 25 tests with no failures.
- Blockers:
  - None remain open for T04.
- Remaining work:
  - T05 depends on T03 and T04.

### T05 - Implement municipality persistence operations and application coordination

- Status: Done
- Dependencies: T03, T04
- Required context:
  [ADR 001 - Application Architecture](../adr/001-application-architecture.md),
  [ADR 002 - Database Strategy](../adr/002-database-strategy.md),
  [municipalities-plan.md](municipalities-plan.md)
- Requirement references:
  REQ-MUN-001, REQ-MUN-015, REQ-MUN-016, REQ-MUN-024

#### Objective

Implement create and retrieve use-case coordination and Spring Data JPA persistence for municipalities.

#### Scope

Includes application operation(s), immutable UUID generation, duplicate-code detection behavior, repository access and mapping among HTTP, domain and persistence representations.

Excludes controller routing and security configuration.

#### Constraints

- Keep HTTP concerns outside the application and domain layers.
- Avoid repository or use-case interfaces without a concrete need.
- Database constraints must remain the concurrency-safe source of duplicate-code enforcement.
- Unknown UUIDs must produce a distinguishable application result.
- Apply Red-Green-Refactor to persistence, lookup and concurrent duplicate-code behavior.
- Preserve a green build after application coordination and persistence operations are complete.

#### Acceptance Criteria

- [x] Valid creation generates one immutable UUID and persists normalized state.
- [x] Creation with a duplicate normalized code does not create a second municipality.
- [x] Retrieval returns the municipality for an existing UUID.
- [x] Retrieval for an unknown UUID produces a not-found application result.
- [x] Concurrent duplicate creation leaves exactly one persisted municipality.
- [x] `mvn clean test` remains green after T05.

#### Verification

- Add focused Spring Data/JPA integration tests against PostgreSQL Testcontainers.
- Add concurrent duplicate-code test coverage.
- Run `mvn clean test`.

#### Approval

- Human approval required: No

#### Execution Record

- Changes:
  - Added `MunicipalityRepository` for Spring Data JPA persistence.
  - Added `MunicipalityService`, `CreateMunicipalityCommand` and `MunicipalityResult` for create/retrieve coordination.
  - Added distinguishable `DuplicateMunicipalityCodeException` and `MunicipalityNotFoundException` application results.
  - Added PostgreSQL Testcontainers integration coverage for creation, normalization, lookup, duplicate codes and concurrent duplicate creation.
- Verification results:
  - RED established on 2026-12-08: `./mvnw -Dtest=MunicipalityServiceTest test` failed because T05 repository and application types did not exist.
  - GREEN on 2026-12-08: `./mvnw -Dtest=MunicipalityServiceTest test` passed 4 tests, including concurrent duplicate creation.
  - `./mvnw clean test` passed 33 tests with no failures.
- Blockers:
  - None remain open for T05.
- Remaining work:
  - T07 and T06 remain pending according to their dependencies and scope.

### T06 - Implement municipality REST create and retrieve contracts

- Status: Done
- Dependencies: T05, T07
- Required context:
  [Municipality specification](municipalities-draft.md),
  [municipalities-plan.md](municipalities-plan.md),
  [Engineering Standards](../ENGINEERING-STANDARDS.md),
  [CR-MUN-002](changes/CR-MUN-002.md)
- Requirement references:
  REQ-MUN-003, REQ-MUN-017 to REQ-MUN-023

#### Objective

Expose the approved municipality create and retrieve HTTP operations.

#### Scope

Includes HTTP DTOs, `POST /api/v1/municipalities`, `GET /api/v1/municipalities/{id}`, response fields, `201`/`200` responses and `Location` header.
It also includes missing/null field handling for AC-MUN-003A and mapping malformed UUIDs, domain validation failures and not-found results from T05 to HTTP responses.

Excludes updates, deletion, listing, filtering and pagination.

#### Constraints

- Keep HTTP DTOs separate from domain and persistence types.
- Keep HTTP mapping, DTO conversion and status/header construction outside the application and domain layers; controllers must not contain business logic.
- Boundary validation must return client-facing RFC 9457 errors, centralized in T07.
- Malformed UUIDs must be distinguishable from unknown UUIDs.
- Apply Red-Green-Refactor to each HTTP contract and missing/null-field behavior.
- Preserve a green build after T06.

#### Acceptance Criteria

- [x] `POST` accepts `code` and `name` and returns `201`, `id`, `code`, `name` and `Location`.
- [x] A name containing 150 approved characters is accepted and a name containing 151 is rejected with `400`.
- [x] `GET` returns `200` and `id`, `code`, `name` for an existing municipality.
- [x] Missing/null input and malformed UUID inputs reach the correct `400` contract.
- [x] AC-MUN-003A is covered: omitted or null `code` or `name` returns `400` through the centralized RFC 9457 handler.
- [x] Unknown UUID retrieval reaches the correct `404` contract.
- [x] Duplicate code creation reaches the correct `409` contract.
- [x] `mvn clean test` remains green after the HTTP adapter is complete.

#### Verification

- Add MockMvc or Spring MVC integration tests for create and retrieve.
- Run focused HTTP contract tests.
- Run `mvn clean test`.

#### Approval

- Human approval required: No

#### Execution Record

- Changes: Added CreateMunicipalityRequest and MunicipalityResponse DTOs, MunicipalityController with POST and GET operations, and municipality HTTP contract tests.
- Verification results: `./mvnw clean -Dtest=MunicipalityControllerTest test` passed 7 tests; `./mvnw clean test` passed 55 tests.
- Blockers: None identified
- Remaining work: Complete implementation and verification

### T07 - Implement centralized RFC 9457 municipality error handling

- Status: Done
- Dependencies: T05
- Required context:
  [Engineering Standards](../ENGINEERING-STANDARDS.md),
  [Municipality specification](municipalities-draft.md),
  [municipalities-plan.md](municipalities-plan.md)
- Requirement references:
  REQ-MUN-022 to REQ-MUN-028

#### Objective

Route all municipality API errors through project-wide centralized RFC 9457 Problem Details handling.

#### Scope

Includes `400`, `404`, `409`, `500`, stable `errorCode` fields, centralized exception handling and suppression of sensitive technical details.

Excludes definition of an identity-provider-specific security taxonomy, resolved in T08.

#### Constraints

- Every API error response must include a stable `errorCode`.
- Do not expose stack traces, SQL details or internal configuration.
- Use only the approved municipality `errorCode` mappings in the [specification](municipalities-draft.md).
- Security errors must use the same centralized handler.
- Apply Red-Green-Refactor to each error mapping and non-disclosure rule.
- Preserve a green build after T07.

#### Acceptance Criteria

- [x] Invalid input and malformed UUIDs return RFC 9457 `400` responses.
- [x] Unknown municipalities return RFC 9457 `404` responses.
- [x] Duplicate codes return RFC 9457 `409` responses.
- [x] Unexpected failures return non-disclosing RFC 9457 `500` responses.
- [x] Stable approved `errorCode` values are testable and repeated consistently.
- [x] Error bodies contain no sensitive technical details.
- [x] `mvn clean test` remains green after centralized error handling is complete.

#### Verification

- Add HTTP tests for each municipality error status.
- Run focused and full `mvn clean test`.

#### Approval

- Human approval required: No
  - The user approved the municipality error-code taxonomy on 2026-12-08.

#### Execution Record

- Changes:
  - Persisted the approved municipality status-to-`errorCode` taxonomy in the specification and aligned the architecture, technical plan and task record.
  - Added `ApiErrorCode`, a shared RFC 9457 `ApiProblemDetailFactory` and centralized `GlobalRestExceptionHandler` mappings for validation, malformed UUID, municipality-not-found, duplicate-code and unexpected errors.
  - Kept client details non-disclosing; unexpected failures are logged and return a generic `500` detail.
- Verification results:
  - `GlobalRestExceptionHandlerTest`: 5 tests passed, including repeated stable validation code and non-disclosure assertions.
  - `./mvnw clean test`: 39 tests passed, 0 failures, 0 errors, 0 skipped, executed in an isolated source copy to avoid rewriting pre-existing dirty `target/` artifacts.
  - `git diff --check` reports trailing whitespace only in a pre-existing generated Surefire report under `target/`; source and documentation changes are clean.
- Blockers:
  - None for T07. The `401`/`403` security error-code mappings remain outside the approved T07 taxonomy and require approval in T08.
- Remaining work:
  - T08 security error responses should use the shared `ApiProblemDetailFactory`.

### T08 - Configure JWT authentication and role authorization

- Status: Pending
- Dependencies: T01, T06, T07
- Required context:
  [Engineering Standards](../ENGINEERING-STANDARDS.md),
  [ADR 001 - Application Architecture](../adr/001-application-architecture.md),
  [Municipality specification](municipalities-draft.md)
- Requirement references:
  REQ-MUN-029 to REQ-MUN-039

#### Objective

Configure stateless OAuth2 JWT bearer authentication and deny-by-default role authorization for municipality operations.

#### Scope

Includes Spring Security configuration, JWT Resource Server configuration hooks, authority mapping, protected create/retrieve operations and RFC 9457 security error responses.

Excludes identity-provider selection and internal user management.

#### Constraints

- All protected API access must require authentication.
- `ADMIN` may create and retrieve.
- `READER` may retrieve only.
- Missing/invalid JWT uses `401`; insufficient permission uses `403`.
- JWT issuer, JWKS endpoint and authority claim mapping remain unresolved until approved.
- Apply Red-Green-Refactor to security configuration and security integration tests.
- Preserve a green build after T08; T09 provides full feature verification.

#### Acceptance Criteria

- [ ] Sessions are stateless.
- [ ] Protected municipality operations deny unauthenticated access.
- [ ] Invalid JWTs return RFC 9457 `401`.
- [ ] `ADMIN` can create and retrieve.
- [ ] `READER` can retrieve.
- [ ] `READER` cannot create and receives RFC 9457 `403`.
- [ ] No other authorities are granted access by default.
- [ ] Security tests exercise the implemented create and retrieve HTTP operations through the centralized RFC 9457 handler.
- [ ] `mvn clean test` remains green after security configuration is complete.

#### Verification

- Add security integration tests for missing, invalid and insufficient tokens.
- Add tests for `ADMIN` and `READER` behavior.
- Run `mvn clean test`.

#### Approval

- Human approval required: Yes
  - Required before selecting the JWT issuer, JWKS endpoint, authority claim mapping and stable `errorCode` values for `401`/`403` security responses.

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### T09 - Complete municipality integration and security verification

- Status: Pending
- Dependencies: T06, T07, T08, T11
- Required context:
  Approved municipality specification,
  [municipalities-plan.md](municipalities-plan.md),
  [Engineering Standards](../ENGINEERING-STANDARDS.md),
  [CR-MUN-002](changes/CR-MUN-002.md)
- Requirement references:
  REQ-MUN-001 to REQ-MUN-039, AC-MUN-003

#### Objective

Verify the municipality feature end-to-end across HTTP, PostgreSQL, security and centralized error behavior.

#### Scope

Includes acceptance-criteria test suites, PostgreSQL integration tests, JWT/security tests and concurrent duplicate-code verification.
It also includes the updated 6-to-10-character municipality-code acceptance criteria after T11 has evolved the implementation.

Excludes production deployment changes covered by T10.

#### Constraints

- Tests must be deterministic and independent of execution order.
- Integration tests must use PostgreSQL Testcontainers.
- Authorization tests must cover all municipality operations.
- Unexpected internal failures must remain non-disclosing.
- Continue Red-Green-Refactor for any defect found by integration or security verification.
- Do not mark T09 Done if a mandatory acceptance criterion is blocked by an unresolved decision; record the blocker in the execution record.

#### Acceptance Criteria

- [ ] AC-MUN-001 through AC-MUN-014 pass or are blocked only by explicitly unresolved decisions.
- [ ] AC-MUN-003A is explicitly verified for omitted and null `code` or `name`.
- [ ] End-to-end creation accepts a 150-character name and rejects a 151-character name with `400`.
- [ ] AC-MUN-003 is explicitly verified for every valid code length from 6 through 10, plus rejection at 5 and 11 characters.
- [ ] Lowercase, surrounding-whitespace, ASCII-character, duplicate-code and concurrent duplicate-code behavior remains correct for 6-to-10-character codes.
- [ ] Exactly one concurrent duplicate-code attempt succeeds and the others return `409`.
- [ ] PostgreSQL constraints enforce case-insensitive code uniqueness.
- [ ] Missing, invalid and insufficient JWT cases pass.
- [ ] `ADMIN` create/retrieve and `READER` retrieve/create-denial behavior pass.
- [ ] `mvn clean test` succeeds.

#### Verification

- Run `mvn clean test`.
- Run the focused municipality HTTP, persistence and security suites.
- Review requirement coverage against REQ-MUN-001 through REQ-MUN-039.

#### Approval

- Human approval required: Yes
  - Required if unresolved JWT or error-code decisions prevent full acceptance verification.

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### T10 - Verify production HTTPS configuration and ECS connectivity

- Status: Pending
- Dependencies: T09
- Required context:
  [ADR 003 - Cloud Deployment Strategy](../adr/003-cloud-deployment-strategy.md),
  [municipalities-plan.md](municipalities-plan.md),
  [Engineering Standards](../ENGINEERING-STANDARDS.md),
  [CR-MUN-002](changes/CR-MUN-002.md)
- Requirement references:
  REQ-MUN-038

#### Objective

Verify production ECS Fargate connectivity over HTTPS after deployment infrastructure is available.

#### Scope

Includes ECS HTTPS listener/TLS configuration review, least-privilege deployment verification and production endpoint connectivity checks.
It also includes runtime verification of mixed application/schema rollout combinations for CR-MUN-002.

Excludes implementation before ECS and certificate infrastructure exist.

#### Constraints

- Production traffic must use HTTPS.
- Do not use plain HTTP as the production target.
- Deployment credentials must remain external and least-privilege.
- This task must not claim cloud verification without an actual deployment or explicit evidence.
- Do not mark T10 Done until HTTPS is verified with deployment evidence.

#### Acceptance Criteria

- [ ] ECS service exposes HTTPS.
- [ ] TLS certificate and listener configuration are valid for the target endpoint.
- [ ] Production retrieval and creation endpoints are reachable over HTTPS where authorization permits.
- [ ] Plain HTTP is not the production endpoint.
- [ ] Deployment verification evidence is recorded.
- [ ] Mixed application/schema combinations are runtime-verified with the actual evolved application and V1/V2 schemas.
- [ ] Runtime verification records whether each rollout combination is supported, and identifies the data-preserving forward-fix procedure for failed or partial rollouts.

#### Verification

- Verify ECS service/listener configuration.
- Connect to the production HTTPS endpoint with approved test credentials or a controlled health/request flow.
- Record status and certificate evidence.
- Runtime-test old/new application combinations against V1/V2 schemas and record each result.

#### Approval

- Human approval required: Yes
  - Required before production verification or deployment changes.

#### Execution Record

- Changes:
- Verification results:
- Blockers:
- Remaining work:

### T11 - Apply and verify the CR-MUN-002 municipality code evolution

- Status: Done
- Dependencies: T03, T04, T05, T06
- Required context:
  [Municipality specification](municipalities-draft.md),
  [Business rules](../BUSINESS-RULES.md),
  [Municipality technical plan](municipalities-plan.md),
  [CR-MUN-002](changes/CR-MUN-002.md),
  [ADR 002 - Database Strategy](../adr/002-database-strategy.md),
  [Engineering Standards](../ENGINEERING-STANDARDS.md)
- Requirement references:
  REQ-MUN-003, REQ-MUN-006, REQ-MUN-007, AC-MUN-003, AC-MUN-004, AC-MUN-005

#### Objective

Evolve the existing municipality implementation from exact-six-character codes to inclusive 6-to-10-character codes without changing unrelated behavior or completed task history.

#### Scope

Includes domain validation, JPA mapping, a forward Flyway V2 migration, database constraints, HTTP and persistence boundary coverage, duplicate-code coverage and migration verification.

Excludes the V1 migration, unrelated municipality requirements, authentication implementation, production HTTPS, and execution of T08/T09/T10.

#### Constraints

- Preserve V1 unchanged.
- Preserve existing 6-character municipality data and normalized values.
- Preserve `uk_municipalities_code` uniqueness and case-insensitive normalized-code behavior.
- Apply TDD and re-evaluate T03, T04, T05 and T06 evidence rather than rewriting historical execution records.
- Verify every valid code length from 6 through 10.
- Document the application/schema compatibility matrix, distinguishing runtime-verified combinations from inferred compatibility.
- Defer executable mixed-version runtime verification to T10.
- Document rollback limitations and require data-preserving forward-fix recovery.
- Do not claim mixed-version runtime readiness without T10 executable evidence.

#### Acceptance Criteria

- [x] Domain validation accepts codes with 6, 7, 8, 9 and 10 ASCII alphanumeric characters after trimming.
- [x] Domain validation rejects codes with 5 or fewer and 11 or more characters, internal whitespace and special characters.
- [x] JPA mapping supports code length 10.
- [x] V2 changes `VARCHAR(6)` to `VARCHAR(10)` and replaces the six-character format constraint with a 6-to-10-character constraint.
- [x] V1 remains unchanged and V2 is applied forward from V1.
- [x] A PostgreSQL Testcontainers migration test starts at V1, inserts existing data, applies V2 and verifies existing rows remain unchanged and 6-to-10-character codes satisfy the evolved constraints.
- [x] Existing 6-character codes remain valid and unchanged after V1-to-V2 migration.
- [x] HTTP and persistence tests cover 6, 7, 8, 9 and 10-character codes and reject 5 and 11-character codes.
- [x] Duplicate and concurrent duplicate code behavior is verified for normalized 6-to-10-character codes.
- [x] A compatibility matrix is documented with runtime-verified V1-to-V2 migration evidence separated from inferred mixed-version combinations.
- [x] Mixed-version runtime verification is deferred explicitly to T10.
- [x] Rollback limitations are documented explicitly with data-preserving forward-fix recovery instead of data deletion or schema downgrade.
- [x] `mvn clean test` succeeds after T11 implementation.

#### Verification

- Apply Red-Green-Refactor to domain, persistence and HTTP boundary tests.
- Run focused domain, persistence and controller suites.
- Run a PostgreSQL Testcontainers V1-to-V2 migration test with existing data.
- Review the application/schema rollout matrix and classify runtime-verified evidence separately from inferred compatibility.
- Defer mixed-version runtime execution to T10.
- Re-run the relevant full Maven suite and record actual results.

#### Approval

- Human approval required: Yes
  - Required before T11 implementation or migration changes.

#### Execution Record

- Changes:
  - Execution started under the separate approval to execute T11.
  - Evolved domain validation to 6 through 10 ASCII alphanumeric characters.
  - Evolved JPA code mapping to length 10.
  - Added forward Flyway V2 migration for storage and format constraints.
- Compatibility evidence:
  - Runtime-verified: V1 migration preserves an existing 6-character row, V2 preserves existing rows and accepts normalized 6-to-10-character codes.
  - Inferred: old exact-six application + V1 schema supports 6-character codes only.
  - Inferred: old exact-six application + V2 schema supports 6-character codes only; 7-to-10-character creates are unsupported by the old application.
  - Inferred: new 6-to-10 application + V1 schema supports 6-character codes only; 7-to-10-character creates are unsupported by the V1 database constraints.
  - Inferred: new 6-to-10 application + V2 schema supports 6-to-10-character codes.
  - The recommended rollout is inferred from the schema and application constraints: migrate V1 to V2 before routing 7-to-10-character creates to the evolved application.
- Rollback limitation:
  - V2 is a forward widening migration and has no inverse migration or automatic schema rollback.
  - Downgrading below V2 with 7-to-10-character rows is unsupported because V1's `VARCHAR(6)` storage and `{6}` format constraint cannot hold them.
  - Recovery after a partial or failed rollout must be data-preserving: retain or restore the evolved application/schema combination and preserve existing rows; do not delete municipality data or destructively alter V2.
  - Executable mixed-version runtime verification remains deferred to T10.
- Verification results:
  - Baseline `mvn clean test` passed before implementation.
  - Red: focused T11 tests failed for 7-to-10 domain and persistence/migration behavior.
  - Green: focused domain, controller, persistence and V1-to-V2 migration suites pass.
  - Final: `mvn clean test` passed with 86 tests, 0 failures, 0 errors and 0 skipped.
- Blockers:
  - None identified in the T11 contract, dependencies or current repository state.
- Remaining work:
  - None for T11 implementation. Mixed-version runtime verification is assigned to T10.

## 4. Pending Decisions and Blockers

- JWT issuer, JWKS endpoint and authority claim mapping.
- Stable `errorCode` mappings for `401`/`403` security responses.
- Environment-specific datasource and JWT property conventions.
- ECS Fargate HTTPS configuration and verification prerequisites.

## 5. Final Verification

- [ ] All stable municipality requirements REQ-MUN-001 through REQ-MUN-039 are mapped to one or more tasks.
- [ ] AC-MUN-001 through AC-MUN-014 are covered by executable verification.
- [ ] Out-of-scope update, delete, listing, filtering, pagination and district/street behavior remain excluded.
- [ ] Existing architecture decisions remain unchanged.
- [ ] No unresolved decision is silently resolved in implementation.
- [ ] The feature passes the relevant unit, security and PostgreSQL integration suites.
- [ ] Production HTTPS is verified only after ECS infrastructure exists.

## 6. Approval

- Status: Approved
- Approved by: User
- Approval date: 2026-12-06
