# Tasks: Retrieve Municipality by Business Code

description: "Implementation tasks for retrieving municipalities by business code"
---

**Input**: Design documents from `/specs/002-retrieve-municipality-by-code/`

**Prerequisites**: Approved plan.md and spec.md; research.md, data-model.md, quickstart.md, and contracts/openapi.yaml

**Tests**: Required by the project constitution and the approved plan. Apply RED-GREEN-REFACTOR: focused tests must fail for the intended reason before production changes, pass after the smallest implementation, and remain green through refactoring.

**Organization**: Tasks are grouped by user story so each priority increment remains independently testable while preserving all feature 001 behavior.

**RED policy**: Only tests for the not-yet-implemented feature 002 behavior are expected to fail. Existing feature 001 regression tests may remain green during RED and MUST NOT be weakened or altered to manufacture failures.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: User story for traceability (`US1`, `US2`, or `US3`)
- Exact repository file paths identify each task's change or verification surface

## Path Conventions

- Production Java: `src/main/java/com/wilkom/citymanagementapi/`
- Test Java: `src/test/java/com/wilkom/citymanagementapi/`
- Feature design: `specs/002-retrieve-municipality-by-code/`

## Phase 1: Setup (Existing Project Baseline)

**Purpose**: Establish the approved feature 001 baseline before introducing behavior

- [X] T001 Verify the untouched feature 001 baseline with `./mvnw clean test` using `pom.xml` and record the actual result before changing any production or test file

---

## Phase 2: Foundational (Blocking Normalization Invariant)

**Purpose**: Establish one domain-owned normalization operation that registration and code retrieval both use

**CRITICAL**: No user story work can begin until this phase is complete

- [X] T002 RED extend `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityValidationTest.java` with focused failing tests for `Municipality.normalizeCode`: accept surrounding whitespace and lowercase, use `Locale.ROOT`, and reject null, empty, whitespace-only, fewer than 6 or more than 10 characters, internal whitespace, punctuation, and non-ASCII letters
- [X] T003 GREEN expose `Municipality.normalizeCode` and use it from the record constructor in `src/main/java/com/wilkom/citymanagementapi/municipality/domain/Municipality.java`, preserving `isValidCode`, trimming, the 6-10 ASCII letter/digit rule, uppercase `Locale.ROOT`, and existing registration behavior
- [X] T004 REFACTOR run the domain and feature 001 registration tests in `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityValidationTest.java` and `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRegistrationServiceTest.java`, then remove duplication without changing their passing outcomes

**Checkpoint**: Municipality code validation and normalization have one tested authority; feature 001 registration remains green

---

## Phase 3: User Story 1 - Retrieve a Municipality by Code (Priority: P1)

**Goal**: Permit ADMIN and READER users to retrieve an existing municipality by a normalized business code and receive the same response as UUID retrieval

**Independent Test**: Retrieve the persisted `AB1234` municipality by `ab1234` and by an encoded surrounding-whitespace form as ADMIN and READER, then compare every `id`, `code`, and `name` field with UUID retrieval

### RED Tests

- [X] T005 [P] [US1] RED extend `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java` with failing tests proving `retrieveByCode` sends the normalized uppercase code to the repository, maps the returned entity, and leaves UUID retrieval expectations intact
- [X] T006 [P] [US1] RED extend `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRetrievalIntegrationTest.java` with a Testcontainers PostgreSQL test that persists through existing registration, finds the same municipality by canonical code with `findByCode`, and proves the successful lookup leaves the stored row unchanged
- [X] T007 [P] [US1] RED extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java` with failing ADMIN and READER tests for `GET /api/v1/municipalities/by-code/{code}`, lowercase and encoded surrounding whitespace, response equality with UUID retrieval, and route selection for the complete two-segment path
- [X] T008 [P] [US1] RED extend `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRetrievalSecurityTest.java` with request-level code-route tests for ADMIN/READER success and unauthenticated, malformed-token, missing-role, malformed-role, and unrecognized-role denial for existing and unknown codes without `id`, `code`, or `name` disclosure
- [X] T009 [P] [US1] RED update `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java` to assert feature 001's two routes remain an unchanged subset of the cumulative feature 002 contract and that the cumulative contract expects exactly registration, UUID retrieval, and code retrieval; demonstrate only the not-yet-implemented code route is missing while unchanged feature 001 assertions remain green

### GREEN Implementation

- [X] T010 [US1] GREEN add the exact derived `findByCode(String normalizedCode)` query to `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRepository.java` without adding a schema or migration
- [X] T011 [US1] GREEN extend `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java` with `retrieveByCode`, normalize through `Municipality.normalizeCode`, query with the canonical value, reuse the mapper, and reuse `MunicipalityNotFoundException` while preserving `retrieve(UUID)`
- [X] T012 [US1] GREEN after T009 add `GET /by-code/{code}` beside the existing UUID route in `src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java`, delegate to code retrieval, and reuse `MunicipalityResponse` without changing the UUID handler
- [X] T013 [US1] GREEN add an exact GET matcher for `/api/v1/municipalities/by-code/*` with `ADMIN` or `READER` in `src/main/java/com/wilkom/citymanagementapi/security/SecurityConfiguration.java`, retaining the existing POST and one-segment GET rules plus deny-by-default

### REFACTOR Verification

- [X] T014 [US1] REFACTOR run the focused service, PostgreSQL integration, API, cumulative route-scope, and request-level security tests in `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRetrievalIntegrationTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java`, and `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRetrievalSecurityTest.java`, retaining both code and UUID retrieval coverage

**Checkpoint**: The cumulative contract and controller expose exactly the approved three routes; successful code lookup satisfies the request-level security contract and remains independently testable without broadening access; UUID retrieval and feature 001 route assertions still pass unchanged. This increment is not deployable until US2 supplies the complete invalid-versus-unknown error contract.

---

## Phase 4: User Story 2 - Understand Unsuccessful Lookups (Priority: P2)

**Goal**: Distinguish invalid municipality codes from valid codes that are not registered, while preserving the missing-segment UUID-route behavior

**Independent Test**: An authorized caller receives 400 `INVALID_MUNICIPALITY_CODE` for invalid complete-route values, 404 `MUNICIPALITY_NOT_FOUND` for a valid unknown code, and 400 `INVALID_MUNICIPALITY_ID` for `/by-code` without a code segment

### RED Tests

- [X] T015 [P] [US2] RED extend `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java` with failing cases for null, empty, whitespace-only, and otherwise invalid codes proving repository access does not occur, plus valid unregistered codes proving `MunicipalityNotFoundException`
- [X] T016 [P] [US2] RED extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java` with failing cases for length 5, length 11, punctuation, internal whitespace, non-ASCII letters, encoded whitespace-only path values, a valid unknown code, and the incomplete `/by-code` request
- [X] T017 [P] [US2] RED extend `src/test/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandlerTest.java` with a failing sanitized mapping test for `InvalidMunicipalityCodeException` to HTTP 400 and `INVALID_MUNICIPALITY_CODE`

### GREEN Implementation

- [X] T018 [US2] GREEN add the feature-owned `InvalidMunicipalityCodeException` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/InvalidMunicipalityCodeException.java` as a conventional class extending `RuntimeException`, following the existing municipality exception constructors, with no raw submitted code in its message
- [X] T019 [US2] GREEN after T018 add `INVALID_MUNICIPALITY_CODE` to `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/ApiErrorCode.java` and map `InvalidMunicipalityCodeException` to a sanitized 400 Problem Detail in `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandler.java`
- [X] T020 [US2] GREEN after T018 update `retrieveByCode` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java` to translate normalization failures into `InvalidMunicipalityCodeException` before repository access and retain not-found handling for valid normalized codes

### REFACTOR Verification

- [X] T021 [US2] REFACTOR after T019 and T020 run the focused service, API, and error-handler tests in `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java`, and `src/test/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandlerTest.java`, confirming raw invalid input is not echoed

**Checkpoint**: Successful, invalid, unknown, denied, and missing-segment outcomes now satisfy the approved security and error contracts without changing UUID error semantics; the complete US1+US2 increment is the first deployable code-retrieval scope

---

## Phase 5: User Story 3 - Preserve Access Controls and Existing Workflows (Priority: P3)

**Goal**: Preserve cumulative route scope, existing workflows, and persisted municipality state after all lookup outcomes

**Independent Test**: Compare the feature 001 and cumulative feature 002 route contracts, run registration, UUID retrieval, security, and excluded-operation regressions, and prove against Testcontainers PostgreSQL that successful, invalid, and unknown lookups leave records unchanged

### RED and Regression Tests

- [X] T022 [P] [US3] REGRESSION extend `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRetrievalIntegrationTest.java` to exercise successful, invalid, and valid-unknown service lookups against Testcontainers PostgreSQL and assert municipality count plus stored `id`, `code`, and `name` remain unchanged; do not force existing read-only behavior to fail

### REFACTOR Verification

- [X] T023 [US3] REFACTOR run the security, PostgreSQL integration, cumulative scope, registration security, and UUID retrieval regression tests in `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRetrievalSecurityTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRetrievalIntegrationTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java`, `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRegistrationSecurityTest.java`, and `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java`, confirming no route or authorization scope was broadened

**Checkpoint**: The cumulative feature contract contains only the approved three routes, records remain unchanged on every lookup outcome, and feature 001 registration, UUID retrieval, security, and excluded-operation protections remain green

---

## Phase 6: Polish & Cross-Cutting Regression Verification

**Purpose**: Reconcile direct and indirect impacts across the municipality feature without changing approved scope

- [X] T024 Review the touched production and test Java files under `src/main/java/com/wilkom/citymanagementapi/municipality/`, `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/`, `src/main/java/com/wilkom/citymanagementapi/security/`, and their mirrored `src/test/java/` paths; remove unused imports and preserve class-based exception conventions, records where appropriate, package boundaries, controlled constructors, injection style, and sanitized errors without adding behavior
- [X] T025 Execute every automated and manual acceptance check in `specs/002-retrieve-municipality-by-code/quickstart.md`, including normalized success, invalid/unknown distinction, missing-segment UUID behavior, security outcomes, PostgreSQL immutability, cumulative contract scope, and verification that no feature 002 Flyway migration exists
- [X] T026 Run the full automated regression suite with `./mvnw clean test` from the repository root using `pom.xml` and verify feature 001 plus feature 002 domain, persistence, service, API, error, security, route-scope, and read-only coverage
- [X] T027 Run `git diff --check` and report the final feature 002 verification in `specs/002-retrieve-municipality-by-code/tasks.md`, recording the actual quickstart, full-suite, and whitespace-check results plus any limitation or failure without claiming completion when evidence is missing

### Feature 002 Verification Evidence

Recorded on 2026-12-18:

- Automated quickstart coverage: PASS through the focused regression matrix (32 tests) and the complete `./mvnw clean test` suite (96 tests, 0 failures, 0 errors, 0 skipped). Test coverage includes normalized ADMIN/READER retrieval, invalid-versus-unknown outcomes, missing-segment UUID behavior, authorization denial without disclosure, firewall rejection of semicolon-bearing paths before application handling, PostgreSQL read-only immutability, registration/UUID regressions, cumulative route scope, and the sanitized error contract.
- Manual quickstart API checks: PASS. Live curl requests confirmed registration, UUID retrieval, ADMIN/READER code retrieval, lowercase and encoded whitespace normalization, invalid and unknown code responses, missing-segment behavior, authentication failures, and unauthorized role denial.
- PostgreSQL migration check: PASS. The only applied Flyway migration present is `V1__create_municipality.sql`; feature 002 adds no migration.
- Full automated suite: PASS. `./mvnw clean test` completed successfully with 96 tests, 0 failures, 0 errors, and 0 skipped in 25.081 seconds.
- Whitespace validation: PASS. `git diff --check` exited with no output.
- Final review correction: PASS. Restored Spring Security's default `StrictHttpFirewall`, restored standard controller `@PathVariable` binding, and verified firewall-rejected semicolon requests produce no `INVALID_MUNICIPALITY_CODE` application response and never invoke retrieval.
- Manual PostgreSQL verification: PASS. The original municipality remained unchanged, with exactly one persisted record and only the V1 Flyway migration applied.
- Standalone Swagger UI verification: PASS. The cumulative OpenAPI 3.1 contract, version 1.1.0, displayed exactly three approved operations. Interactive Swagger requests were not executed.
- Non-blocking observation: Semicolon-bearing paths returned HTTP 400 in MockMvc and HTTP 401 in the running Tomcat application. Both rejected the request without exposing municipality data. The exact cause of the status difference was not established.
- Final status: COMPLETED. All 27 tasks verified. No known blocking issue within the approved feature 002 scope

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependency
- **Foundational (Phase 2)**: Depends on T001; blocks all user stories
- **US1 (Phase 3)**: Depends on T004; T009 must demonstrate the cumulative route-contract gap before controller implementation T012, request-level security tests T008 must precede exact matcher T013, and T012-T013 are required before the T014 checkpoint
- **US2 (Phase 4)**: Depends on US1 so the secured complete route exists; T019 depends on exception creation T018, and T020 depends on T018
- **US3 (Phase 5)**: Depends on US1 secured route behavior and US2 stabilized error behavior
- **Polish (Phase 6)**: Depends on all desired stories

### User Story Dependency Graph

```text
Phase 1 Baseline
        |
        v
Phase 2 Shared Municipality normalization
        |
        v
US1 Secured existing-code retrieval (P1)
        |
        v
US2 Complete invalid-vs-unknown error contract (P2, first deployable)
        |
        v
US3 Security and feature 001 regressions (P3)
        |
        v
Full cumulative verification
```

### Within Each User Story

- RED tests before GREEN production changes
- Shared invariant normalization before service behavior
- Repository before service usage
- Service before controller exposure
- Cumulative route-contract RED assertion before controller exposure
- Security RED tests before the exact matcher; both complete before the US1 checkpoint
- Exception creation before its handler mapping or service translation
- Error type and API mapping before invalid-code behavior is considered complete
- REFACTOR verification preserves existing tests and behavior; existing regressions may pass during RED

## Parallel Opportunities

### User Story 1

- T005, T006, T007, T008, and T009 can run in parallel because they change different test files after the foundational normalization task

### User Story 2

- T015, T016, and T017 can run in parallel across service, API, and error-handler test files
- T018 starts before dependent tasks T019 and T020; do not execute the handler or service exception changes in parallel with exception creation

## Implementation Strategy

### First Deployable Increment (User Stories 1 and 2)

1. Complete Phase 1 and Phase 2
2. Complete US1 through T014, including the RED cumulative route-contract update, request-level authorization, and the exact matcher
3. Complete US2 through T021, including sanitized invalid-code and existing not-found contracts
4. Stop and validate normalized lookup, response equality, denied access, invalid versus unknown outcomes, missing-segment behavior, and unchanged UUID retrieval
5. Treat US1+US2 as the first deployable increment only after its approved security and error contracts pass

### Incremental Delivery

1. Add shared normalization with feature 001 regression proof
2. Add US1 secured successful retrieval
3. Add US2 explicit invalid and unknown outcomes to complete the deployable retrieval contract
4. Add US3 cumulative route and PostgreSQL immutability regressions
5. Execute the quickstart, full `./mvnw clean test`, `git diff --check`, and final evidence reporting

### Direct and Indirect Regression Coverage

- **Direct**: New repository query, retrieval service operation, controller route, invalid-code exception, error mapping, and exact security matcher
- **Indirect**: Domain registration normalization, registration uniqueness, UUID retrieval and invalid-UUID conversion, route selection, response mapping, excluded operations, security defaults, sanitized unexpected errors, PostgreSQL persistence immutability, and the unchanged feature 001 OpenAPI contract

## Notes

- `[P]` marks only tasks that operate on different files without an incomplete dependency
- Every user story task carries its `[USn]` label
- Every task includes an exact repository path or an approved repository command
- Existing feature 001 regression tests may already pass during RED; do not introduce artificial failures
- No task adds a table, column, index, constraint, dependency, migration, DTO, aggregate, update, deletion, listing, pagination, or user-management behavior
