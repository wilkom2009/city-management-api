# Tasks: Municipality Registration and Retrieval

**Status**: Approved for incremental implementation

**Approval Date**: 2026-12-15

**Execution Policy**: Execute only explicitly authorized
tasks whose dependencies and approval gates are satisfied.
Blocked tasks must not be implemented or bypassed.

**Input**: Design documents from `/specs/001-municipality-registration-retrieval/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/openapi.yaml

**Tests**: Tests are required by the project constitution's non-negotiable Red-Green-Refactor TDD principle.

**Organization**: Tests precede corresponding behavior implementation. Blocked tasks are separated from executable work and identify every approval dependency.

**Approved scope refinement**:

- **Phase A**: Complete application development and end-to-end local verification using locally generated RS256 JWTs. Externalize the verification public key, issuer, and audience; validate signature, issuer, audience, and expiration with 60 seconds of clock skew; map `roles` values `ADMIN` and `READER` to `ROLE_ADMIN` and `ROLE_READER`; keep authentication stateless and authorization deny-by-default. Do not require OIDC discovery or a running identity provider. Never commit private keys or credentials, and do not expose a token-generation API.
- **Phase B (deferred)**: Deployment, CI/CD, cloud infrastructure, production key management, and real identity-provider integration.

**Task Conventions**:

- **BLOCKED**: Must not be implemented or assumed until the named approval is recorded.
- `P`: Can run in parallel because it modifies a different file and has no unresolved dependency on another task.

## Phase 1: Setup

**Purpose**: Project initialization and approved infrastructure replacement

- [x] T001 Remove H2 and H2 Console dependencies and replace with Spring Data JPA, PostgreSQL JDBC, Flyway, OAuth2 Resource Server/JWT, and Bean Validation in `pom.xml`
- [x] T002 Add JUnit Jupiter, Mockito, Spring MVC/security test support, and Testcontainers PostgreSQL dependencies using Spring Boot dependency management in `pom.xml`
- [x] T003 [P] Replace H2-oriented application settings with approved external PostgreSQL property placeholders in `src/main/resources/application.yaml`
- [x] T004 [P] Update the Spring Boot context test for PostgreSQL-aware test configuration in `src/test/java/com/wilkom/citymanagementapi/CityManagementApiApplicationTests.java`

**Dependencies**: T001 and T002 modify the same dependency manifest and must complete before T003. T003 and T004 modify different files and may run in parallel after setup dependencies.

## Phase 2: Foundational Tests and Infrastructure

**Purpose**: Establish executable foundation after tests demonstrate the required failures

**CRITICAL**: No executable user-story implementation may begin before its corresponding foundational test and implementation prerequisites are complete.

### Foundational tests before implementation

- [x] T013 [P] Add failing code-normalization and code-boundary unit tests in `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityValidationTest.java`
- [x] T015 [P] Add failing PostgreSQL migration/persistence tests for UUID, normalized code, uniqueness, and database constraints in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityPersistenceIntegrationTest.java`
- [x] T043 [P] Add failing RFC 9457 response-handler tests for stable `errorCode` values, field validation metadata, malformed JSON, unknown ID, duplicate code, framework 5xx sanitization, and sanitized 500 responses in `src/test/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandlerTest.java`
- [x] T048 [P] Add failing JWT validation tests using ephemeral RSA keys for RS256 signature acceptance/rejection, issuer, audience, expiration, acceptance within the 60-second expired-token skew, and rejection beyond that boundary in `src/test/java/com/wilkom/citymanagementapi/security/JwtValidationTest.java`; do not commit key material
- [x] T049 [P] Add failing role-conversion tests for exact `roles` array values mapping to `ROLE_ADMIN` and `ROLE_READER`, and for missing, malformed, or unrecognized values granting no authority, in `src/test/java/com/wilkom/citymanagementapi/security/JwtRoleConverterTest.java`
- [x] T050 [P] Add failing security-policy tests for stateless sessions, deny-by-default on non-feature routes, and sanitized 401/403 responses in `src/test/java/com/wilkom/citymanagementapi/security/SecurityConfigurationTest.java`

**Dependencies**: T013 must fail before T006 and T017. T015 must fail before T005-T008. T043 must fail before T009.

### Executable foundational implementation

- [x] T005 Create the versioned Municipality schema migration in `src/main/resources/db/migration/V1__create_municipality.sql` with UUID primary key `id`, required `code` stored as `varchar(10)` matching `^[A-Z0-9]{6,10}$` and unique, and required `name` stored as `varchar(150)` with the approved 2-150-character invariant
- [x] T006 [P] Create the Municipality domain aggregate with UUID, normalized code, trimmed name, and immutable identifier in `src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java`
- [x] T007 [P] Create the Municipality JPA persistence model for required fields `id` as UUID, `code` as `varchar(10)` with the unique canonical value, and `name` as `varchar(150)` in `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityEntity.java`
- [x] T008 [P] Create the Spring Data Municipality repository in `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRepository.java`
- [x] T009 Implement shared RFC 9457 error codes, ProblemDetail creation, and global exception handling in `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/ApiErrorCode.java`, `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/ApiProblemDetailFactory.java`, and `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandler.java`

**Dependencies**: T005 depends on T015. T006-T008 depend on their corresponding domain/persistence tests and are independent after T005. T009 depends on T043.

### Approved foundational local JWT security work

- [x] T010 [P] After T048 fails, configure RS256 verification from externally supplied public key, issuer, and audience, including expiration validation with 60 seconds of clock skew, in `src/main/resources/application.yaml` and `src/main/java/com/wilkom/citymanagementapi/security/SecurityConfiguration.java`; do not use OIDC discovery or remote JWKS
- [x] T011 After T049 fails, map exact `roles` claim values `ADMIN` and `READER` to `ROLE_ADMIN` and `ROLE_READER` in `src/main/java/com/wilkom/citymanagementapi/security/JwtRoleConverter.java`
- [x] T012 After T050 fails, add sanitized authentication entry-point and access-denied handlers for `UNAUTHENTICATED` and `FORBIDDEN` in `src/main/java/com/wilkom/citymanagementapi/security/ApiSecurityHandlers.java`

**Dependencies**: T048 must fail before T010; T049 must fail before T011; T050 must fail before T012 and T032. T011 depends on T010.

**Checkpoint**: Executable foundation is ready after T005-T012 and their corresponding tests pass. No external identity-provider approval gate remains for Phase A.

## Phase 3: User Story 1 - Register a municipality (Priority: P1) - MVP

**Goal**: Allow an ADMIN to validate, normalize, persist, and register a municipality while guaranteeing concurrent duplicate-code rejection.

**Independent Test**: Submit valid and invalid registration details as an ADMIN and verify the resulting record or 400/409 outcome without relying on retrieval.

### Tests for User Story 1 before implementation

- [x] T014 [P] Add failing MVC registration tests for 201, field validation 400, malformed JSON 400, duplicate 409, and sanitized 500 responses in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRegistrationApiTest.java`
- [x] T016 [P] Add failing PostgreSQL concurrency integration test proving exactly one equivalent code registration succeeds in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityConcurrencyIntegrationTest.java`
- [x] T045 Add explicit acceptance test that different municipalities may share the same valid name when their codes differ in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityPersistenceIntegrationTest.java`
- [x] T047 [P] Add focused registration application-service tests for validation, application-generated UUID, persistence, and duplicate-code translation in `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRegistrationServiceTest.java`

**Dependencies**: T013 precedes T017. T014 must fail before T021. T016 precedes T019. T045 precedes T019 and T005 if it exposes a missing database invariant. T047 must fail before T019-T020.

### Executable implementation for User Story 1

- [x] T017 Implement application-domain code normalization and validation: trim surrounding whitespace, reject non-ASCII input, require 6-10 ASCII letters/digits after trimming, and uppercase with `Locale.ROOT` in `src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java`
- [x] T019 Implement the registration application service and application-generated UUID in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRegistrationService.java`
- [x] T020 Implement request/response mapping and duplicate-code translation for `MunicipalityCodeConflict` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityMapper.java`

**Dependencies**: T017 depends on T013. T019 depends on T016, T017, T018, and T047 and follows T006-T008. T020 depends on T019, T009, and T047.

### Blocked implementation for User Story 1

- [x] T037 Add focused unit tests for the approved name allowlist, Unicode code-point boundaries, case preservation, and rejection of decomposed combining marks, curly apostrophes, and non-ASCII dash variants in `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityValidationTest.java`
- [x] T018 Implement name trimming and Unicode code-point validation for 2-150 characters using Unicode letters, U+0020 spaces, ASCII apostrophe (`'`), and ASCII hyphen-minus (`-`), with no additional Unicode normalization and rejection of decomposed combining marks, curly apostrophes, and non-ASCII dash variants, in `src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java`
- [x] T021 After T010-T012, T014, T018-T020, and T044 — Implement `POST /api/v1/municipalities` with ADMIN authorization, 201 `Location`, normalized response, and RFC 9457 errors in `src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java`

**Dependencies**: T037 must fail before T018. T018 depends on T017 and T037 and is mandatory before T019, T021, and T023. T021 depends on T010-T012, T014, T018-T020, and T044; no identity-provider approval gate remains.

- [x] T023 BLOCKED until T017-T021 and T044 are complete — Verify the Red-Green-Refactor cycle for executable registration tests with `./mvnw -Dtest=MunicipalityValidationTest,MunicipalityRegistrationApiTest,MunicipalityPersistenceIntegrationTest,MunicipalityConcurrencyIntegrationTest,MunicipalityRegistrationServiceTest,MunicipalityRegistrationSecurityTest test`
- [x] T044 [P] Add failing registration security tests for 401/403 behavior and denial of missing, malformed, READER, unrecognized, and unauthorized roles in `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRegistrationSecurityTest.java`; demonstrate failure before T021

**Checkpoint**: User Story 1 core implementation is testable independently after executable tasks pass. T044 must fail before T021; `/api/v1` is already approved.

## Phase 4: User Story 2 - Retrieve a municipality (Priority: P2)

**Goal**: Allow an ADMIN or READER to retrieve a municipality by UUID without municipality-specific visibility restrictions.

**Independent Test**: Retrieve known records separately as ADMIN and READER, reject unknown UUIDs, and deny unauthorized roles.

### Tests for User Story 2 before implementation

- [x] T024 [P] Add failing MVC tests for 200 retrieval as ADMIN/READER request behavior, unknown UUID 404, invalid UUID 400, and sanitized 500 in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java`
- [x] T025 [P] Add failing application-service tests for exact UUID lookup and municipality-not-found mapping in `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java`
- [x] T026 [P] Add failing PostgreSQL retrieval tests for persisted UUID, normalized code, and case-preserved name in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRetrievalIntegrationTest.java`

**Dependencies**: T024-T026 must fail before T027 and T029.

### Executable implementation for User Story 2

- [x] T027 Implement municipality-by-UUID lookup in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java`

**Dependencies**: T027 depends on T025-T026 and T006-T008.

### Implementation and verification for User Story 2

- [x] T029 After T010-T012, T027, and T030 — Implement `GET /api/v1/municipalities/{id}` with ADMIN/READER authorization and 200/400/404 responses in `src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java`
- [x] T030 [P] Add failing JWT/role behavior tests for ADMIN and READER retrieval and denial of missing, malformed, unrecognized, and other roles in `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRetrievalSecurityTest.java`; demonstrate failure before T029
- [x] T031 BLOCKED until T027, T029 and T030 are complete — Verify the Red-Green-Refactor cycle for executable retrieval tests with `./mvnw -Dtest=MunicipalityRetrievalApiTest,MunicipalityRetrievalServiceTest,MunicipalityRetrievalIntegrationTest,MunicipalityRetrievalSecurityTest test`

**Checkpoint**: User Stories 1 and 2 core behavior is testable independently after T023 and T031 pass; remaining work is dependency-ordered Phase A implementation, not provider approval.

## Phase 5: Cross-Cutting API and Security Completion

**Purpose**: Complete shared HTTP/security behavior without broadening scope

- [x] T032 After T050 fails, configure stateless Spring Security so no HTTP session is created and all municipality routes plus all other routes are deny-by-default in `src/main/java/com/wilkom/citymanagementapi/security/SecurityConfiguration.java`
- [x] T033 Implement and verify the approved `roles` claim shape and `ROLE_` authority mapping in `src/main/java/com/wilkom/citymanagementapi/security/JwtRoleConverter.java` after T049
- [x] T036 Publish the approved initial `/api/v1` contract route metadata while preserving `specs/001-municipality-registration-retrieval/contracts/openapi.yaml` as the approved API contract; compatibility and deprecation policy remain deferred

**Dependencies**: T032 depends on T050; T033 follows T049 and T011. T036 uses the already approved initial `/api/v1` version.

## Phase N: Explicit Exclusions and Polish

**Purpose**: Verify excluded functionality, Unicode-dependent edges, and cross-cutting concerns

- [x] T046 [P] Add explicit acceptance tests proving municipality updates, deletion, listing, pagination, and internal user-management operations are not exposed by the API or OpenAPI contract in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java`
- [x] T038 [P] Remove all H2/H2 Console references and profiles from `pom.xml`, `src/main/resources/`, and `src/test/resources/`
- [x] T039 [P] Review all municipality and security code for secrets, SQL/logging disclosure, and OWASP input/output protections across `src/main/java/com/wilkom/citymanagementapi/`
- [x] T040 Run the PostgreSQL/Testcontainers and local JWT API verification portions of `specs/001-municipality-registration-retrieval/quickstart.md` after the corresponding implementation tasks; no identity provider is required
- [x] T041 Run `./mvnw clean test` and report the actual result, including explicitly blocked test coverage and any failed or skipped areas
- [x] T042 [P] Document external PostgreSQL and local JWT public-key/issuer/audience configuration and local API verification in `src/main/resources/application.yaml` or `README.md`; do not document or commit private keys or credentials

**Dependencies**: T039 depends on executable implementation tasks. T040 depends on the local JWT and PostgreSQL implementation tasks. T041 runs all currently runnable tests and reports any remaining limitations. T042 follows T010-T012.

## Dependencies & Execution Order

- Setup: T001-T004; T001 and T002 share `pom.xml` and must not be marked parallel.
- Foundational tests: T015 and T043 must precede T005-T009, respectively.
- Foundational implementation: T005 precedes T006-T008. T006-T008 precede US1/US2 application implementation.
- JWT foundation: T048-T050 are test-first prerequisites for T010-T012 and T032; T010 precedes T011; T011 precedes T012 and T033. T044 must fail before T021; T030 must fail before T029. T010-T012 precede the secured API operations, T040 local verification, and T042 documentation.
- Name validation: T037 precedes T018; T018 is mandatory before T019, T021, and T023.
- Initial API version: `/api/v1` is approved; T036 publishes the approved contract and compatibility/deprecation policy remains deferred.
- User Story 1: T013 precedes T017; T014 is a test-first prerequisite of T021 only; T016 precedes T019; T045 precedes T019; T047 is a test-first prerequisite of T019-T020; T018 precedes T019.
- User Story 2: T024-T026 precede T027 and T029; T027 precedes T029.
- Polish: T046, T038, T037, and T036 are executable now. Local JWT configuration and verification are Phase A work after their TDD prerequisites; Phase B deployment and identity-provider integration remain deferred.

## MVP and Incremental Delivery

1. Complete T001-T004 setup.
2. Demonstrate T015 and T043 failures, then implement T005-T009 foundation.
3. Demonstrate US1 tests T013-T016, T045, and T047 failing; implement T017; demonstrate T037 failing, then implement T018; implement T019-T020 after T047 (and T016 before T019), with T018 complete before T019. T014 remains test-first only for T021.
4. Demonstrate US2 tests T024-T026 failing, then implement T027.
5. Demonstrate T048-T050 failing before implementing the corresponding JWT validation, role conversion, error handling, and stateless/deny-by-default configuration. Demonstrate T044 and T030 failing before implementing their secured API operations; demonstrate T014 failing before implementing T021.
6. Complete T036 for the approved `/api/v1` contract; compatibility/deprecation policy remains deferred.
7. Run T040-T041 and report actual results and remaining blockers.

## Deferred Scope and Remaining Decisions

- **Phase B**: Deployment, CI/CD, cloud infrastructure, production key management, and real identity-provider integration, including OIDC discovery.
- **Local developer tooling**: The team may standardize a local JWT-signing utility for manual smoke tests; this is not an application API and does not block Phase A. Tests use ephemeral key pairs and must not commit private keys or credentials.

## Final Verification — Phase A

**Date**: 2026-12-17

**Status**: Completed

- Manual end-to-end verification: 12/12 checks passed.
- Automated regression: 77 tests passed.
- Failures: 0.
- Errors: 0.
- Skipped: 0.
- Build: SUCCESS.
- Git diff check: Passed.
- Advanced JWT validation, concurrency and sanitized
  server errors are covered by automated verification.
- No known blocking issue within the approved Phase A scope.
- Phase B deployment and identity-provider integration
  remain deferred.
