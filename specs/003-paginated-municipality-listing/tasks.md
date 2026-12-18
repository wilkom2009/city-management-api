---
description: "Task list for paginated municipality listing"
---

# Tasks: Paginated Municipality Listing

**Input**: Design documents from `/specs/003-paginated-municipality-listing/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/openapi.yaml](./contracts/openapi.yaml), and [quickstart.md](./quickstart.md)

**Tests**: Required. Follow Red-Green-Refactor for every behavior increment and demonstrate focused failures before implementation.

**Organization**: Tasks are grouped by user story so each priority can be implemented, verified, and reported as an independently testable increment.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependency on another incomplete task)
- **[Story]**: User story mapping: US1 through US6
- Every task includes an exact repository-relative file path

## Phase 1: Setup (Baseline and Evidence)

**Purpose**: Establish the approved starting point without changing historical feature artifacts

- [ ] T001 Record the current branch and current `HEAD`, verify that the clean baseline passes with `./mvnw clean test`, record the actual command result and any environment limitations in `specs/003-paginated-municipality-listing/verification.md`, confirm the approved input artifacts in `specs/003-paginated-municipality-listing/{plan.md,spec.md,research.md,data-model.md,quickstart.md,contracts/openapi.yaml}` are present, and establish the FR-039 baseline that feature work must not switch branches, commit, or push without separate human authorization

---

## Phase 2: Foundational (Cumulative Scope and Security Expectations)

**Purpose**: Introduce collection route and security expectations before endpoint implementation, while preserving features 001 and 002

**CRITICAL**: Introduce exact cumulative route and request-level security expectations before controller implementation, then demonstrate the intended RED state without disabling any existing regression test

- [ ] T002 [P] Update `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java` to load all three contracts from `specs/001-municipality-registration-retrieval/contracts/openapi.yaml`, `specs/002-retrieve-municipality-by-code/contracts/openapi.yaml`, and `specs/003-paginated-municipality-listing/contracts/openapi.yaml`; assert feature 001 routes are a subset of feature 002, feature 002 routes are a subset of feature 003, the feature 003 contract has exactly the four approved operations, implemented `MunicipalityController` routes equal the feature 003 contract, and collection GET is no longer classified as excluded
- [ ] T003 [P] Add `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityListingSecurityTest.java` with exact expectations for `GET /api/v1/municipalities` ADMIN/READER access, 401 for missing or malformed tokens, 403 for authenticated users lacking both roles, security precedence over malformed listing parameters, sanitized responses, and no application-service or repository interaction on denied requests; authorized access is expected to contribute RED until implemented, while denial/security-precedence assertions may already pass against deny-by-default behavior
- [ ] T004 Run the focused route and security tests from `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java` and `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityListingSecurityTest.java` together with the existing registration/retrieval security regressions; require RED only for the genuinely missing implemented collection route and any missing authorized ADMIN/READER access, record already-satisfied deny/401/403/no-interaction checks and feature 001/002 regressions as passing evidence, never manufacture failures for satisfied behavior, and append the results to `specs/003-paginated-municipality-listing/verification.md`

**Checkpoint**: Cumulative route/security expectations are active and failing for the intended missing behavior

---

## Phase 3: User Story 1 - Retrieve and Page the Municipality Collection (Priority: P1) - MVP

**Goal**: Return a stable, database-paginated municipality page with defaults, complete metadata, and unchanged item mapping

**Independent Test**: With a known municipality dataset, each ADMIN and READER can retrieve valid pages with correct metadata, invalid pagination returns sanitized 400 before data access, denied requests retain security precedence, and the cumulative route and security contract tests pass

### RED Tests for User Story 1

- [ ] T005 [P] [US1] Add focused parsing and validation tests in `src/test/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequestTest.java` for omitted `page=0` and `size=20`, valid boundaries, signed base-10 syntax, blank/fractional/non-numeric/duplicate values, ranges `page >= 0` and `size 1..100`, and the division-based `page × size <= 2147483647` bound
- [ ] T006 [P] [US1] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java` to require database-side pageable execution, mapped immutable page content, requested page metadata, and reuse of `MunicipalityMapper`
- [ ] T007 [P] [US1] Add `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java` using Testcontainers PostgreSQL to prove native page selection, default code-ascending order, stable repeated requests, `totalElements`, `totalPages`, empty collections, and valid out-of-range pages
- [ ] T008 [P] [US1] Add `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java` with MockMvc expectations for ADMIN and READER pages, the five page response fields, unchanged item fields, empty/out-of-range pages, invalid pagination as sanitized HTTP 400 `INVALID_REQUEST`, no raw supplied values, and no repository access for invalid input
- [ ] T009 [P] [US1] Extend `src/test/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandlerTest.java` with the sanitized listing-query mapping while retaining exact UUID conversion, municipality-code, and unexpected-error mappings
- [ ] T010 [US1] Run the focused US1 tests from `src/test/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequestTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java`, and `src/test/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandlerTest.java`; include the existing route/security and feature 001/002 regressions, confirm the intended collection failures while recording any already-passing regressions as pass, and append RED evidence to `specs/003-paginated-municipality-listing/verification.md`

### GREEN Implementation for User Story 1

- [ ] T011 [US1] Create `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/InvalidMunicipalityListingQueryException.java` as a feature-owned exception containing no raw query value or implementation detail
- [ ] T012 [US1] Create `src/main/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequest.java` as an immutable raw multi-value boundary that validates page and size defaults, single occurrence, exact integer syntax, ranges, and the overflow-safe offset bound before service access
- [ ] T013 [US1] Create `src/main/java/com/wilkom/citymanagementapi/municipality/application/command/MunicipalityListingQuery.java` and `src/main/java/com/wilkom/citymanagementapi/municipality/api/response/MunicipalityPageResponse.java` as records for validated page criteria and `content`, `page`, `size`, `totalElements`, and `totalPages`
- [ ] T014 [US1] Extend `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandler.java` to map `InvalidMunicipalityListingQueryException` to generic sanitized HTTP 400 `INVALID_REQUEST` without changing existing UUID, code, validation, security, or internal-error mappings
- [ ] T015 [US1] Implement the paginated read operation in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java`, using sorted `Pageable`/`Page`, executing no write, and mapping through `MunicipalityMapper`
- [ ] T016 [US1] Add the collection GET handler to `src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java`, bind the raw listing request, delegate to the retrieval service, and map the returned page to `MunicipalityPageResponse`
- [ ] T017 [US1] Extend `src/main/java/com/wilkom/citymanagementapi/security/SecurityConfiguration.java` with an exact `GET /api/v1/municipalities` matcher granting ADMIN and READER only; preserve POST ADMIN-only, by-code and UUID retrieval grants, the deny-by-default rule, stateless policy, authentication entry points, CSRF behavior, and the rest of the existing firewall configuration

### REFACTOR and Evidence for User Story 1

- [ ] T018 [US1] Run the focused US1, cumulative route-scope, request-level security, existing feature 001/002 regression, and exception-mapping tests under `src/test/java/com/wilkom/citymanagementapi/`; require the cumulative route and security suites to pass before the US1 GREEN checkpoint, refactor within listing boundaries, and record the passing outcome in `specs/003-paginated-municipality-listing/verification.md`

**Checkpoint**: US1 is GREEN as an internal development milestone with exact route/security and fundamental sanitized validation; it is not an externally complete feature until US4 satisfies the full approved listing contract

---

## Phase 4: User Story 2 - Sort Municipalities Dynamically (Priority: P2)

**Goal**: Apply supported code/name criteria in supplied priority order with case-insensitive directions and deterministic ties

**Independent Test**: Request every field/direction and combined `name,desc` plus `code,asc`; results follow the database's case-insensitive name collation and contain no duplicated sort field

### RED Tests for User Story 2

- [ ] T019 [P] [US2] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequestTest.java` for omitted sort, exact supported fields, case-insensitive directions, supplied priority order, `code ASC` tie-break insertion only when omitted, explicit blank values, duplicate fields, whitespace, unsupported fields/directions, incomplete criteria, extra delimiters, and sanitized listing-query exceptions
- [ ] T020 [P] [US2] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java` and `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java` with PostgreSQL-backed code/name ascending and descending cases, case-insensitive name order, equal-name code tie-breaking, multi-criteria order, and sanitized 400 responses
- [ ] T021 [US2] Run the focused sort tests from T019-T020 together with enabled US1 and feature 001/002 regressions, confirm only the new sort behavior fails for the intended missing implementation, and record RED evidence in `specs/003-paginated-municipality-listing/verification.md`

### GREEN Implementation for User Story 2

- [ ] T022 [US2] Extend `src/main/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequest.java` and `src/main/java/com/wilkom/citymanagementapi/municipality/application/command/MunicipalityListingQuery.java` to parse repeated ordered `sort` values exactly as `field,direction`, reject and sanitize every malformed state, canonicalize directions, and append code ascending only when code is absent
- [ ] T023 [US2] Extend `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java` to construct native `Sort` in client priority order, using `Sort.Order.ignoreCase()` only for name and direct ordering for normalized code

### REFACTOR and Evidence for User Story 2

- [ ] T024 [US2] Run the sorting tests in `src/test/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequestTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java`, and `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java` plus the enabled route, security, US1, and feature 001/002 regressions; refactor request-to-sort translation while preserving all passing outcomes and record evidence in `specs/003-paginated-municipality-listing/verification.md`

**Checkpoint**: US1 and US2 are GREEN with cumulative regressions; this remains an internal milestone until the full contract is complete

---

## Phase 5: User Story 3 - Filter Municipalities by Code and Name (Priority: P3)

**Goal**: Apply literal, case-insensitive prefix and substring filters in the database with AND semantics before counting and pagination

**Independent Test**: Domain-valid fixtures show the correct code-prefix, name-substring, combined-filter, blank-filter, filtered-metadata, `%` literal, `_` literal, and `\` literal behavior

### RED Tests for User Story 3

- [ ] T025 [P] [US3] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java` with PostgreSQL cases for case-insensitive prefix/substring matching, AND semantics, blank inactive filters, non-blank whitespace preservation, literal `%`, `_`, and `\`, filtered totals, empty filtered pages, and sorting before pagination
- [ ] T026 [P] [US3] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequestTest.java`, and `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java` to require one filtering-only application criteria object, duplicate-filter rejection with sanitized 400, unchanged non-blank literals, combined filters, and filtered page metadata
- [ ] T027 [US3] Run the focused filter tests from T025-T026 together with all enabled US1/US2 and feature 001/002 regressions, confirm the new filter behavior fails for the intended missing implementation, and record RED evidence in `specs/003-paginated-municipality-listing/verification.md`

### GREEN Implementation for User Story 3

- [ ] T028 [US3] Create `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingSpecification.java` to construct one AND-combined filtering-only `Specification` with database `lower`, bound values, and `\` escaping for literal `\`, `%`, and `_` before prefix/substring wildcards are added
- [ ] T029 [US3] Extend `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityRepository.java` with `JpaSpecificationExecutor<MunicipalityEntity>` while retaining `findByCode` unchanged
- [ ] T030 [US3] Extend `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java` to execute the filtering-only specification with the sorted pageable, leaving sorting in Spring Data `Pageable` rather than Criteria
- [ ] T031 [US3] Extend `src/main/java/com/wilkom/citymanagementapi/municipality/application/command/MunicipalityListingQuery.java` and `src/main/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequest.java` so duplicate filters are sanitized 400s, omitted/empty/blank filters become inactive, and every non-blank filter value remains unchanged

### REFACTOR and Evidence for User Story 3

- [ ] T032 [US3] Run all filter-focused tests in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequestTest.java`, and `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java` plus all enabled US1/US2 and feature 001/002 regressions; refactor escaping/specification construction without moving filtering or ordering into memory and record PostgreSQL evidence in `specs/003-paginated-municipality-listing/verification.md`

**Checkpoint**: US3 independently verifies literal database filtering and filtered metadata while cumulative regressions remain enabled; the feature is still an internal milestone

---

## Phase 6: User Story 4 - Combine Controls and Validate Safely (Priority: P4)

**Goal**: Complete the approved contract by combining controls, extend the already-present validation to the full query grammar, and preserve read-only/security guarantees

**Independent Test**: Valid combined queries filter, sort, and paginate in that order; the complete malformed/duplicate query matrix returns sanitized 400 before data access; security denies first; rows remain byte-for-byte unchanged

### RED Tests for User Story 4

- [ ] T033 [P] [US4] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequestTest.java` for simultaneous valid controls and the complete duplicate/malformed matrix across `page`, `size`, `sort`, `codePrefix`, and `nameContains`, reusing the fundamental page validation established in US1
- [ ] T034 [P] [US4] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java` for every combined and invalid query shape in `specs/003-paginated-municipality-listing/quickstart.md`, exact sanitized `INVALID_REQUEST` Problem Details, absent raw supplied values/internal SQL, valid maximum offset, and valid out-of-range pages
- [ ] T035 [P] [US4] Extend `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityListingSecurityTest.java` to prove malformed combined queries are denied with 401/403 before parsing and never reach the service or repository
- [ ] T036 [P] [US4] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java` to combine page, size, repeated sort priority, both literal filters, filtered metadata, and out-of-range selection and to snapshot every row before/after successful and failed listing requests
- [ ] T037 [US4] Run the focused combined-query, validation, API, security, and read-only tests from T033-T036 together with all enabled US1-US3 and feature 001/002 regressions; require RED only for assertions that expose genuinely missing combined behavior, record assertions already satisfied by US1-US3 and all regressions as passing evidence without artificial failures, and if the complete group is already GREEN record that no additional US4 RED gap exists and treat T038-T039 as conditional/no-op rather than inventing work

### GREEN Implementation for User Story 4

- [ ] T038 [US4] If T037 identifies a genuine combined-parser gap, extend `src/main/java/com/wilkom/citymanagementapi/municipality/api/request/MunicipalityListingRequest.java` and `src/main/java/com/wilkom/citymanagementapi/municipality/application/command/MunicipalityListingQuery.java` to compose pagination, validated ordered sort, and optional literal filters while preserving the US1/US2 sanitized validation paths and rejecting every duplicate scalar or filter; otherwise record this task as a no-op justified by the T037 evidence
- [ ] T039 [US4] If T037 identifies a genuine combined-execution gap, refactor `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java` only as needed to execute the complete filter/specification/sort/page pipeline in PostgreSQL and retain no-write behavior and existing retrieval methods; otherwise record this task as a no-op justified by the T037 evidence

### REFACTOR and Evidence for User Story 4

- [ ] T040 [US4] Run the full US1-US4 listing matrix, cumulative route/security checks, enabled feature 001/002 regressions, and exception mappings under `src/test/java/com/wilkom/citymanagementapi/`; require the complete approved endpoint contract to pass, verify security precedence/no data access/sanitized errors/read-only behavior, and record evidence in `specs/003-paginated-municipality-listing/verification.md`

**Checkpoint**: The full approved collection contract is satisfied; only now is the endpoint treated as externally complete

---

## Phase 7: User Story 5 - Seed Fictional Municipalities for Local Verification (Priority: P5)

**Goal**: Provide an explicitly invoked, non-destructive, idempotent PostgreSQL seed with deterministic varied fictional names and fast explicit failure on impossible requests

**Independent Test**: Same-N and smaller-N reruns retain exact intended rows without overwrites or deletes, collisions are skipped, N=0 writes nothing, startup/Flyway never executes the script, and impossible/exhausted counts fail explicitly

### RED Tests for User Story 5

- [ ] T041 [US5] Add `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalitySeedScriptIntegrationTest.java` using isolated Testcontainers PostgreSQL and an actual `psql -v ON_ERROR_STOP=1 -v seed_count=... -f scripts/seed-municipalities.sql` invocation to verify deterministic exact UUID/code/name tuples, same-N idempotence, smaller-N retention, unrelated-row preservation, code and UUID collision skips, and N=0 no writes
- [ ] T042 [US5] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalitySeedScriptIntegrationTest.java` with separate isolated database scenarios for sufficiently varied deterministic domain-valid fictional names, the normal `CM00000000`-through-`CM99999999` namespace, invalid/non-negative count rejection, bounded exhaustion, and immediate rejection of `seed_count > 100000000` without exhaustive iteration; exercise exhaustion with a test-only `seed_namespace_last_ordinal` override so the normal full namespace remains unchanged
- [ ] T043 [US5] Run the focused seed integration test through its actual `psql` process path, confirm the intended RED failure is the absent `scripts/seed-municipalities.sql`, keep all existing regressions enabled, and record RED evidence and any local `psql` prerequisite limitation in `specs/003-paginated-municipality-listing/verification.md`

### GREEN Implementation for User Story 5

- [ ] T044 [US5] Create `scripts/seed-municipalities.sql` with an explicit `seed_count` parameter, no destructive operations, `INSERT ... ON CONFLICT DO NOTHING` or an equivalent non-overwriting strategy, deterministic `md5('city-management-api:municipality-seed:' || code)::uuid` identity, and exact-tuple prior-seed recognition
- [ ] T045 [US5] Implement deterministic candidate advancement in `scripts/seed-municipalities.sql` that defaults to the full `CM00000000`-through-`CM99999999` namespace, skips code/UUID collisions, generates sufficiently varied domain-valid fictional names, preserves all existing and earlier rows, stops when at least N eligible exact tuples exist, and raises a nonzero SQL error at finite exhaustion without a success claim; accept an optional validated `seed_namespace_last_ordinal` used only by isolated tests to bound exhaustion
- [ ] T046 [US5] Add bounded validation at the start of `scripts/seed-municipalities.sql` so invalid counts, counts greater than 100,000,000, or a `seed_namespace_last_ordinal` outside `0..99999999` fail immediately; when the override is omitted retain the normal last ordinal `99999999`, and let N=0 exit without writes

### REFACTOR and Evidence for User Story 5

- [ ] T047 [US5] Run the seed integration tests in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalitySeedScriptIntegrationTest.java` through actual `psql` invocations against isolated PostgreSQL state, verify `scripts/seed-municipalities.sql` remains outside `src/main/resources/db/migration/` and unreferenced by startup, refactor only for clearer collision/exhaustion control flow, and record idempotence plus explicit-failure evidence in `specs/003-paginated-municipality-listing/verification.md`

**Checkpoint**: The seed is independently repeatable, explicit-only, non-destructive, and useful for manual list verification

---

## Phase 8: User Story 6 - Preserve Existing Municipality Capabilities (Priority: P6)

**Goal**: Preserve feature 001 registration/UUID retrieval and feature 002 code retrieval, cumulative route scope, authorization, and read-only behavior

**Independent Test**: All existing feature 001/002 tests pass unchanged, only the four approved cumulative operations exist, excluded paths remain denied, historical artifacts are unchanged, and listing requests never mutate data

### Cumulative Regression Tests for User Story 6

- [ ] T048 [P] [US6] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java` to preserve the exact cumulative route equality established by T002, add contract subset and historical feature 001/002 artifact assertions, prove all excluded update/delete/user operations are denied, and prove only collection GET is added by feature 003
- [ ] T049 [US6] Keep the complete feature 001 and 002 regression set enabled and run it from `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRegistrationApiTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRegistrationServiceTest.java`, `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalServiceTest.java`, and `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRegistrationSecurityTest.java` plus `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityRetrievalSecurityTest.java`; record passes normally during incremental RED runs and do not manufacture failures
- [ ] T050 [P] [US6] Extend `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityListingApiTest.java` and `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityListingIntegrationTest.java` to compare municipality count and complete row values before/after successful, empty, and invalid collection requests

### Regression Evidence for User Story 6

- [ ] T051 [US6] Run all route, security, registration, UUID retrieval, code retrieval, listing, persistence, and seed tests identified in `specs/003-paginated-municipality-listing/quickstart.md`; execute focused additions before any required regression fix, fix only regressions attributable to feature 003, and record each suite's actual result and any limitation in `specs/003-paginated-municipality-listing/verification.md`

**Checkpoint**: Feature 003 is a strict additive extension with proven feature 001/002 compatibility

---

## Phase 9: Polish and Cross-Cutting Verification

**Purpose**: Complete cumulative automated regression, manual quickstart evidence, artifact preservation, and final evidence reporting

- [ ] T052 After T040 and T051 complete, run the manual endpoint scenarios from `specs/003-paginated-municipality-listing/quickstart.md` against a locally running API and an isolated PostgreSQL test database, covering defaults, combined filters/sorts, literal metacharacters, boundary offsets, out-of-range pages, sanitized 400s, and ADMIN/READER/anonymous/unauthorized outcomes; record actual status and response evidence in `specs/003-paginated-municipality-listing/verification.md`
- [ ] T053 After T047 and before any shared final verification, execute the documented explicit `psql -v ON_ERROR_STOP=1 -v seed_count=... -f scripts/seed-municipalities.sql` flow from `specs/003-paginated-municipality-listing/quickstart.md` in a non-production isolated PostgreSQL database; rerun same and smaller N values, verify varied names, retention, collisions, N=0, and no automatic startup/Flyway execution, then record actual results in `specs/003-paginated-municipality-listing/verification.md`
- [ ] T054 Verify with `git diff --exit-code -- specs/001-municipality-registration-retrieval specs/002-retrieve-municipality-by-code` and focused contract tests in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java` that all historical feature 001 and 002 artifacts remain unchanged
- [ ] T055 After T052-T054 complete, run `git diff --check` and `./mvnw clean test` from the repository root, require both to succeed, explicitly report any skipped Testcontainers or environment limitation rather than treating it as pass, and append complete final evidence and changed-file summary to `specs/003-paginated-municipality-listing/verification.md`
- [ ] T056 Review the diff for `src/main/java/com/wilkom/citymanagementapi/`, `src/test/java/com/wilkom/citymanagementapi/`, and `scripts/seed-municipalities.sql`; confirm no migration under `src/main/resources/db/migration/`, no dependency change in `pom.xml`, no raw parameter/SQL leakage, no listing writes, no unrelated refactor, and no secret or credential material
- [ ] T057 After T056, verify FR-039 by comparing the current branch and `HEAD` with the T001 baseline; require branch continuity and unchanged `HEAD`, verify that no task executed `git commit` or `git push`, and record that any commit or push remains prohibited unless separately authorized by the human approver

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies; establishes baseline evidence
- **Foundational (Phase 2)**: Depends on Setup and BLOCKS endpoint implementation; exact cumulative route/request-level security expectations must be introduced and observed failing before implementation
- **US1 (Phase 3)**: Depends on Foundational; is the first internal increment and MUST add fundamental pagination validation, sanitized exception handling, exact security configuration, and cumulative route/security GREEN before checkpoint
- **US2 (Phase 4)**: Depends on US1 pagination and listing request/service flow
- **US3 (Phase 5)**: Depends on US1/US2 and adds the filtering-only persistence capability
- **US4 (Phase 6)**: Depends on US1-US3 and completes the full approved combined contract; earlier checkpoints remain internal milestones
- **US5 (Phase 7)**: Can start after Setup because it is an independent PostgreSQL development script; the manual scenarios are verified after endpoint behavior exists
- **US6 (Phase 8)**: Depends on US1-US4 endpoint completion and reruns cumulative regressions without disabling existing tests
- **Polish (Phase 9)**: Depends on all desired stories; manual API and seed verification use isolated state, run sequentially when writing evidence, and final checks include `git diff --check`
- **Workflow guard (T057)**: Depends on T001 and T056; closes the FR-039 branch, commit, and push verification after all planned work

### User Story Dependency Graph

```text
Foundational route/security RED
              |
             US1 (MVP: page)
              |
             US2 (sort)
              |
             US3 (filter)
              |
             US4 (combine + validate)
              |
             US6 (regressions)

Setup -----> US5 (seed; independently implementable on isolated PostgreSQL)

US1 + US2 + US3 + US4 + US5 + US6 -----> Polish
```

### Within Each User Story

1. Add or update focused externally observable tests
2. Run the focused group and record the intended RED failure while existing regressions may remain GREEN
3. Implement the smallest complete behavior that satisfies the group
4. Run GREEN verification
5. Refactor within existing feature boundaries while retaining passing evidence

---

## Parallel Opportunities

- **Foundational**: T002 and T003 update separate route and security test surfaces in parallel; T004 executes them after both are ready
- **US1 RED**: T005-T009 can be authored in parallel across separate request, service, persistence, controller, and error test files; T010 executes and records the RED batch
- **US2-US4**: Their RED test tasks marked `[P]` can proceed in parallel within each story, then converge on the shared request/service implementation
- **US5**: T041 and T042 use isolated scenarios in one test file; if one worker owns that file, edit them sequentially and never share a live database
- **US6**: T048-T050 cover independent cumulative, historical, and read-only assertions
- **Polish**: T052 and T053 are intentionally sequential because they share manual evidence and must not contend for database state; neither is marked parallel
- **Evidence writes**: Only one task at a time appends to `specs/003-paginated-municipality-listing/verification.md`

---

## Parallel Example: User Story 1

```text
T005: MunicipalityListingRequestTest.java - defaults and fundamental validation
T006: MunicipalityRetrievalServiceTest.java - pageable service orchestration
T007: MunicipalityListingIntegrationTest.java - PostgreSQL native page behavior
T008: MunicipalityListingApiTest.java - MockMvc page and sanitized validation contract
T009: GlobalRestExceptionHandlerTest.java - sanitized listing exception mapping
```

## Parallel Example: User Story 4

```text
T033: Complete combined request parser matrix
T034: MockMvc combined and sanitized malformed-query responses
T035: Security precedence and no-interaction assertions
T036: Combined PostgreSQL behavior and read-only snapshots
```

---

## Implementation Strategy

### First Increment (User Story 1)

1. Complete Phase 1 baseline evidence
2. Complete Phase 2 exact cumulative route/request-security RED expectations
3. Implement US1 pagination, fundamental validation, sanitized exception mapping, and exact security authorization
4. **STOP and VALIDATE**: require cumulative route/security plus enabled regressions to pass before recording US1 as an internal GREEN milestone

### Incremental Delivery

1. Foundation ready: exact cumulative route and security policy expectations exist
2. Add US1: native page endpoint, page validation, sanitized errors, and exact security rule
3. Add US2: deterministic dynamic sorting
4. Add US3: literal database filtering
5. Add US4: combined controls, complete query validation extensions, read-only guarantees, and full contract GREEN
6. Add US5: explicit idempotent development seed
7. Add US6: feature 001/002 regression and cumulative contract assurance with existing tests continuously enabled
8. Finish with sequential isolated manual verification, historical-artifact checks, `git diff --check`, full Maven evidence, and final report

---

## Notes

- Do not modify feature 001 or 002 artifacts under `specs/001-municipality-registration-retrieval/` or `specs/002-retrieve-municipality-by-code/`.
- Do not add a Flyway migration or run the seed during startup.
- Keep all filtering, ordering, counting, offset application, and page-content selection in PostgreSQL.
- Validate the JPA offset bound before repository access.
- Use records and controlled constructors for immutable request/query/response types.
- Keep existing regression tests enabled throughout all RED/GREEN increments; a passing regression is valid RED evidence and does not require an artificial failure.
- Execute and record focused RED tests before each corresponding implementation increment.
- Treat a passing assertion from an earlier increment or regression suite as valid evidence; do not manufacture a failure merely to maintain a RED label.
- Use isolated PostgreSQL state and the actual `psql` command to verify the seed script; never run manual seed and API checks concurrently against shared data.
- Treat US1-US3 as internal milestones; do not report the public contract complete until US4 GREEN.
- Every success criterion needs reproducible automated or manual evidence; a skipped Testcontainers check is a reported limitation, not a pass.
