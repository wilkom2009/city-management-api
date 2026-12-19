# Feature 003 Implementation Verification

## T001 - Baseline and evidence

- Branch: `learning/spec-kit-from-scratch`
- Baseline `HEAD`: `bc149159782b365fbfa93d7ce9f21d26306e3aa4`
- Approved inputs present: `plan.md`, `spec.md`, `research.md`, `data-model.md`,
  `quickstart.md`, and `contracts/openapi.yaml`
- Workflow guard: feature 003 work must remain on the baseline branch, and no commit
  or push is authorized.
- Initial command: `./mvnw clean test`
- Initial result: **environment-blocked** because Docker Desktop was not running.
  - `60` tests were discovered; `0` assertion failures, `9` Testcontainers
    initialization errors, and `51` executable tests passed.
  - Testcontainers reported that `/var/run/docker.sock` was unavailable and could
    not find a valid Docker environment.
- After starting the installed Docker Desktop prerequisite, the unchanged
  baseline was verified in an isolated detached worktree at the recorded `HEAD`.
  - Command: `./mvnw clean test`
  - Result: **PASS** — `96` tests, `0` failures, `0` errors, `0` skipped.
  - The isolated worktree was removed after verification.

## T002-T004 - Foundational RED expectations

- T002 and T003 were added and compiled successfully as part of the focused batch.
- Command:
  `./mvnw -Dtest=MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
- Initial result: **BLOCKED by environment**. All four suites failed during
  Testcontainers initialization before assertions because Docker Desktop was not
  running. No intended missing-route or authorized-role RED assertion was observable.
- The original active-branch run and its environment limitation above are retained
  unchanged as historical evidence.
- T004 was completed in a detached isolated worktree at
  `bc149159782b365fbfa93d7ce9f21d26306e3aa4`. Only the updated
  `MunicipalityScopeTest` and new `MunicipalityListingSecurityTest` were overlaid
  on the baseline; the listing implementation was absent.
- Command:
  `./mvnw -Dtest=MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
- Isolated baseline result: **RED as intended** — `26` tests, `2` failures,
  `0` errors, `0` skipped.
  - `MunicipalityScopeTest` failed because the implemented controller lacked the
    approved collection GET route.
  - `MunicipalityListingSecurityTest.permitsListingForAdminAndReader` failed
    because the baseline deny-by-default policy returned 403 instead of 200.
  - The remaining 24 route, denial, 401/403 precedence, no-interaction, and
    feature 001/002 regression assertions passed.
- The isolated worktree was removed after evidence capture. It did not modify the
  active branch or `HEAD`.

## T005-T010 - User Story 1 RED evidence

- Added focused request, service, persistence, API, route/security, and
  exception-handler expectations.
- Command:
  `./mvnw -Dtest=MunicipalityListingRequestTest,MunicipalityRetrievalServiceTest,MunicipalityListingIntegrationTest,MunicipalityListingApiTest,GlobalRestExceptionHandlerTest,MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
- Result: **RED as intended at test compilation**. The missing
  `InvalidMunicipalityListingQueryException`, `MunicipalityListingRequest`, and
  `MunicipalityListingQuery` listing surfaces produced five compile errors before
  implementation.

## T011-T018 - User Story 1 GREEN and regression evidence

- Implemented immutable page/query/response records, sanitized listing-query error
    mapping, native sorted Spring Data pagination, the collection GET handler, and an
    exact ADMIN/READER GET security matcher.
- Non-container focused verification:
    - Command:
      `./mvnw -Dtest=MunicipalityListingRequestTest,MunicipalityRetrievalServiceTest,GlobalRestExceptionHandlerTest test`
    - Result: **PASS** — `24` tests, `0` failures, `0` errors, `0` skipped.
- Required route/security/API/PostgreSQL checkpoint:
    - Command:
      `./mvnw -Dtest=MunicipalityListingIntegrationTest,MunicipalityListingApiTest,MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
    - Result: **PASS** — `31` tests, `0` failures, `0` errors, `0` skipped.
    - The security suites confirmed 401/403 precedence, sanitized responses, and no
      service/repository interaction on denied collection requests.
- T018 cumulative feature 001/002, listing, route, security, pagination, and
    exception-mapping regressions:
    - Result: **PASS** — `83` tests, `0` failures, `0` errors, `0` skipped.
- Final prescribed verification:
    - Command: `./mvnw clean test`
    - Result: **PASS** — `114` tests, `0` failures, `0` errors, `0` skipped.
- `git diff --check` passed.
- Branch and `HEAD` remained `learning/spec-kit-from-scratch` and
    `bc149159782b365fbfa93d7ce9f21d26306e3aa4`; no commit or push was performed.

## F01 corrective review - raw HTTP parameter binding

- Added HTTP-level regressions in `MunicipalityListingApiTest` for omitted, empty,
  surrounding-whitespace, malformed, comma-bearing, and repeated `page`/`size`
  values, while retaining the no-repository-access assertion for invalid input.
- Before correction, command:
  `./mvnw -Dtest=MunicipalityListingApiTest test`
- Pre-correction result: **RED** — `5` tests, `1` failure, `0` errors, `0` skipped.
  The request containing explicit `page=` unexpectedly returned 200 because
  individual `@RequestParam List<String>` binding produced an empty list, which the
  request validator interpreted as omitted.
- A focused HTTP binding probe verified the installed Spring MVC 7.1 behavior:
  - Explicit empty `List<String>` values are dropped, producing zero elements.
  - Surrounding whitespace is trimmed.
  - One comma-bearing occurrence is split into multiple elements.
  - Repeated occurrences are retained in supplied order.
  - Probe result: **PASS** — `4` tests, `0` failures, `0` errors, `0` skipped.
- Correction:
  - The collection handler now binds one native
    `@RequestParam MultiValueMap<String, String>`.
  - `MunicipalityListingRequest.from(...)` copies original page/size value lists,
    preserving empty values, whitespace, comma text, and repeated occurrences for
    validation.
  - The same full parameter map remains available to extend the request boundary
    for repeated `sort` and literal filter values without implementing those
    T019+ behaviors now.
- Corrected focused verification command:
  `./mvnw -Dtest=MunicipalityListingApiTest,MunicipalityListingRequestTest,MunicipalityRetrievalServiceTest test`
- Corrected focused result: **PASS** — `17` tests, `0` failures, `0` errors,
  `0` skipped.
- Corrected cumulative T001-T018 checkpoint, including route, security, feature
  001/002 regressions, pagination, and binding:
  - Result: **PASS** — `90` tests, `0` failures, `0` errors, `0` skipped.
- Final prescribed verification after the correction:
  - Command: `./mvnw clean test`
  - Result: **PASS** — `121` tests, `0` failures, `0` errors, `0` skipped.
- `git diff --check` passed.
- Historical feature 001 and 002 artifact directories had no diff.
- Branch and `HEAD` remained `learning/spec-kit-from-scratch` and
  `bc149159782b365fbfa93d7ce9f21d26306e3aa4`.

## Scope boundary

This evidence closes only the internal US1 milestone for T001-T018. Sorting,
filtering, combined controls, seed tooling, and the remaining full feature 003
contract tasks T019-T057 were not implemented.

## T019-T024 - User Story 2 sorting

- T019 and T020 added request, PostgreSQL, and MockMvc expectations for exact
  repeated sort grammar, direction canonicalization, priority, case-insensitive
  name ordering, code tie-breaking, and sanitized malformed-query responses.
- RED command:
  `./mvnw -Dtest=MunicipalityListingRequestTest,MunicipalityListingIntegrationTest,MunicipalityListingApiTest,MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
- RED result: **FAIL as intended**. Test discovery could not load the missing
  `MunicipalityListingQuery.SortCriterion` type, exposing the absent validated
  sort model; no sort behavior was manufactured as a failure.
- GREEN implementation extends the existing raw `MultiValueMap` request boundary,
  preserves the US1 constructors/defaults, appends code ascending only when code
  is absent, and builds native `Sort` orders in supplied priority. Name uses
  `Sort.Order.ignoreCase()`; normalized code uses direct ordering.
- GREEN command:
  `./mvnw -Dtest=MunicipalityListingRequestTest,MunicipalityListingIntegrationTest,MunicipalityListingApiTest,MunicipalityRetrievalServiceTest,MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
- GREEN result: **PASS** — `52` tests, `0` failures, `0` errors, `0` skipped.
- PostgreSQL evidence covered code/name ascending and descending behavior,
  case-insensitive equal-name groups, explicit and appended code tie-breaking,
  multi-criteria priority, and unchanged page metadata.

## Active scope boundary

T001-T024 are implemented and verified. T025-T040 remain in progress; T041-T057,
including SQL seed work, are outside the current authorization.

## T025-T032 - User Story 3 literal filtering

- T025 and T026 added request, service, PostgreSQL, and MockMvc coverage for
  case-insensitive code-prefix/name-substring filters, AND composition, duplicate
  rejection, inactive blank values, unchanged non-blank literals, escaped LIKE
  metacharacters, filtered metadata, and filtered empty pages.
- RED command:
  `./mvnw -Dtest=MunicipalityListingRequestTest,MunicipalityRetrievalServiceTest,MunicipalityListingIntegrationTest,MunicipalityListingApiTest,MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
- RED result: **FAIL as intended at test compilation** with two errors:
  `MunicipalityRepository` did not expose
  `findAll(Specification, Pageable)` because it lacked
  `JpaSpecificationExecutor`.
- GREEN implementation adds one filtering-only
  `MunicipalityListingSpecification`, lower/LIKE expressions with bound values,
  escape processing for `\`, `%`, and `_`, and the Spring Data
  `JpaSpecificationExecutor` capability. Sorting remains exclusively in the
  sorted `Pageable`.
- Focused API verification after clearing stale incremental output:
  `./mvnw clean -Dtest=MunicipalityListingApiTest test`
  — **PASS**, `9` tests, `0` failures, `0` errors, `0` skipped.
- Cumulative GREEN command:
  `./mvnw -Dtest=MunicipalityListingRequestTest,MunicipalityRetrievalServiceTest,MunicipalityListingIntegrationTest,MunicipalityListingApiTest,MunicipalityScopeTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest test`
  — **PASS**, `60` tests, `0` failures, `0` errors, `0` skipped.
- PostgreSQL evidence proved database-side filtering/counting, AND semantics,
  sorting before pagination, filtered totals, valid out-of-range pages, inactive
  blanks, preserved surrounding whitespace, and literal `%`, `_`, and `\`.

## Active scope boundary

T001-T032 are implemented and verified. T033-T040 remain in progress; T041-T057,
including SQL seed work, are outside the current authorization.

## T033-T040 - User Story 4 combined controls

- T033-T036 added the complete combined duplicate/malformed matrix, valid
  maximum-offset coverage, repeated sort priority with both literal filters,
  exact sanitized `INVALID_REQUEST` assertions, 401/403 precedence, explicit
  non-disclosure of supplied control values and SQL text, filtered out-of-range
  metadata, and byte-for-byte row snapshots across successful/failed listing
  validation paths.
- T037 command:
  `./mvnw clean -Dtest=MunicipalityListingRequestTest,MunicipalityListingApiTest,MunicipalityListingSecurityTest,MunicipalityListingIntegrationTest,MunicipalityRetrievalServiceTest,MunicipalityScopeTest,GlobalRestExceptionHandlerTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest,MunicipalityRegistrationApiTest,MunicipalityRetrievalApiTest,MunicipalityRegistrationServiceTest test`
- T037 result: **PASS** — `97` tests, `0` failures, `0` errors, `0` skipped.
  The complete combined group was already GREEN through the US1-US3
  implementation, so there was no genuine additional RED gap and no artificial
  failure was created.
- T038 and T039 are verified no-ops: no parser or execution defect was exposed;
  the composed request already preserves pagination, ordered sort, optional
  filters, sanitized validation, database execution, and no-write behavior.
- Initial T040 command: `./mvnw clean test`
- Initial T040 result: **PASS** — `140` tests, `0` failures, `0` errors,
  `0` skipped.
- `git diff --check` passed at the initial T040 checkpoint.
- After the final locale-safe direction-canonicalization refinement, the
  T040 command `./mvnw clean test` was rerun and remained **PASS** — `140`
  tests, `0` failures, `0` errors, `0` skipped.
- The final scope checks passed: `git diff --check`, no changes under the
  feature 001/002 specification directories, and no
  `scripts/seed-municipalities.sql` file.

## Scope stop

Implementation stops at T040 as authorized. US1-US4 are complete; no SQL seed
or T041-T057 work was implemented.

## F01 corrective verification - bound listing filter values

- Before correction, the actual Hibernate 7.4.15 SQL log for a filtered
  listing showed inlined text:
  `lower(me1_0.code) like lower('alpha%')` and
  `lower(me1_0.name) like lower('%RIVER%')`.
- The corresponding JDBC bind trace contained only the offset and fetch-size
  parameters, proving `CriteriaBuilder.literal()` did not preserve the approved
  bound-value requirement.
- Added a PostgreSQL integration regression that captures generated SQL,
  requires `lower(?)` for both filter operands, and rejects the distinctive
  `unique-code-filter` and `unique-name-filter` values from SQL text.
- Correction uses Hibernate's native `HibernateCriteriaBuilder.value(...)`
  API inside the filtering-only specification.
- Focused verification command:
  `./mvnw -Dtest=MunicipalityListingRequestTest,MunicipalityListingApiTest,MunicipalityListingIntegrationTest test`
- Result: **PASS** — `32` tests, `0` failures, `0` errors, `0` skipped.
  Generated SQL contained:
  `lower(me1_0.code) like lower(?)` and
  `lower(me1_0.name) like lower(?)`, including the filtered count query.

## F02 corrective verification - canonical sort direction

- Added request and HTTP regressions for the Unicode lookalike direction
  `code,aſc`.
- RED result: **FAIL as intended** — request validation leaked an
  `IllegalArgumentException` to the service layer, and the HTTP test observed
  500 instead of 400.
- Correction canonicalizes with `Locale.ROOT` first and then accepts only the
  exact ASCII canonical values `asc` and `desc`.
- Focused command and result are the same 32-test PASS recorded for F01:
  `MunicipalityListingRequestTest`, `MunicipalityListingApiTest`, and
  `MunicipalityListingIntegrationTest` all passed. The HTTP regression observed
  sanitized `400 INVALID_REQUEST`.

## T041-T047 - PostgreSQL seed implementation

- T043 RED command:
  `./mvnw -Dtest=MunicipalitySeedScriptIntegrationTest#generatesVariedDomainNamesFromTheNormalFullNamespace test`
- RED result: **FAIL as intended** — the test reported
  `Missing seed script: scripts/seed-municipalities.sql`.
- The seed integration suite uses isolated Testcontainers databases and executes
  actual `psql -v ON_ERROR_STOP=1 -v seed_count=... -f
  /tmp/seed-municipalities.sql` processes inside the PostgreSQL container.
  A host-level `psql` prerequisite is therefore not required.
- GREEN command:
  `./mvnw -Dtest=MunicipalitySeedScriptIntegrationTest test`
- GREEN result: **PASS** — `5` tests, `0` failures, `0` errors, `0` skipped.
- Verified evidence:
  - deterministic UUID/code/name tuples and sufficiently varied domain-valid
    fictional names;
  - normal namespace progression from `CM00000000` with default terminal
    ordinal `99999999`;
  - same-N idempotence, smaller-N retention, unrelated-row retention, and
    N=0 with no municipality writes;
  - code and UUID collisions are skipped while later ordinals fill the
    requested minimum;
  - malformed, negative, and over-limit counts fail; invalid namespace bounds
    fail; bounded exhaustion fails nonzero with the explicit `namespace
    exhausted` message and rolls back partial work;
  - the seed remains outside Flyway and application startup resources.

## T048-T051 - cumulative regression evidence

- Focused route, read-only, and contract command:
  `./mvnw -Dtest=MunicipalityListingApiTest,MunicipalityListingIntegrationTest,MunicipalityScopeTest test`
- Focused result: **PASS** — `23` tests, `0` failures, `0` errors, `0` skipped.
- `MunicipalityScopeTest` verifies exact cumulative route equality, excluded
  operations, and SHA-256 checksums for all approved feature 001 and 002
  artifacts.
- Listing tests compare count and complete row values before and after
  successful, empty, and invalid requests. Sanitized error assertions verify
  that both `secret-a` and `secret-b`, not only generic sensitive prefixes and
  SQL text, are absent from responses.
- T051 complete regression command:
  `./mvnw -Dtest=MunicipalityScopeTest,MunicipalityRegistrationApiTest,MunicipalityRetrievalApiTest,MunicipalityListingApiTest,MunicipalityListingSecurityTest,MunicipalityRegistrationSecurityTest,MunicipalityRetrievalSecurityTest,MunicipalityRegistrationServiceTest,MunicipalityRetrievalServiceTest,MunicipalityListingRequestTest,MunicipalityListingIntegrationTest,MunicipalitySeedScriptIntegrationTest,GlobalRestExceptionHandlerTest test`
- T051 result: **PASS** — `105` tests, `0` failures, `0` errors, `0` skipped.
- Required full command: `./mvnw clean test`
  - Result: **PASS** — `148` tests, `0` failures, `0` errors, `0` skipped.
- `git diff --check`: **PASS**.

## Current authorized scope boundary

Implementation and verification stop at T051. T052 and subsequent tasks remain
unchecked and unimplemented. No commit or push was performed.

## T052 - live HTTP endpoint verification

- Started a disposable PostgreSQL 17 container named
  `city-management-api-feature003-verify` on loopback port `55432`, with a
  dedicated `feature003_verify` database and no access to existing development
  data.
- Started the real Spring Boot application on loopback port `18080` with
  ephemeral local RSA test keys and generated ADMIN, READER, and OTHER JWTs.
- Flyway startup applied the existing `V1` migration. Before fixture insertion:
  - `select version ... from flyway_schema_history`: `1`
  - `select count(*) from municipality`: `0`
  - This proved startup and Flyway did not automatically insert seed data.
- Registered six domain-valid fixtures through actual authenticated
  `POST /api/v1/municipalities` requests; every response was HTTP 201.
- Executed a 28-scenario live `curl` matrix with JSON/status assertions.
  Successful cases included:
  - ADMIN and READER defaults (`content` code order, page 0, size 20);
  - `page=1&size=2`;
  - repeated `sort=name,desc&sort=code,asc` with deterministic name tie order;
  - literal AND filters `codePrefix=alpha&nameContains=river`;
  - combined pagination/filter/sort controls;
  - literal `%`/`_` filters and blank-filter behavior;
  - preserved surrounding-space literals;
  - empty out-of-range and maximum-supported-offset pages;
  - malformed, duplicate, unsupported, over-limit, and Unicode-lookalike sort
    validation (`code,aſc`);
  - duplicate `secret-a`/`secret-b` filters with assertions that neither value
    appeared in the sanitized 400 Problem Details.
- Security precedence was observed through the real running server:
  - anonymous malformed query: HTTP 401 `UNAUTHENTICATED`;
  - malformed bearer token: HTTP 401 `UNAUTHENTICATED`;
  - valid OTHER-role token with malformed query: HTTP 403 `FORBIDDEN`.
- Read-only live check:
  - before: `a3417cee9ce86728aad6125851048882|6`
  - after successful combined listing and invalid duplicate-filter request:
    `a3417cee9ce86728aad6125851048882|6`
  - The complete row fingerprint and count were unchanged.
- Live matrix final assertion: **PASS**, 28 scenarios.

## T053 - live psql seed verification

- The seed check used actual `docker exec ... psql -v ON_ERROR_STOP=1 ... -f
  /tmp/seed-municipalities.sql` processes against the isolated dedicated
  `feature003_verify` database.
- Before seeding, inserted three preservation fixtures: one unrelated row, a
  code collision at `CM00000000`, and a UUID collision for deterministic
  candidate `CM00000001`.
- `seed_count=6`: **PASS**; total count became 9 and the output retained the
  normal terminal namespace `99999999`.
- Same `seed_count=6` rerun: **PASS**; complete database fingerprint remained
  `383864f6fa57dac88fd8f1f2df7d25b0|9`.
- `seed_count=8`: **PASS**; grew to 11 rows with fingerprint
  `0373ade7e743ff9f9e4ad9c7830ec1b7`.
- Smaller `seed_count=3`: **PASS**; fingerprint remained unchanged.
- `seed_count=0`: **PASS**; fingerprint remained unchanged.
- Final database assertions:
  - exact deterministic seed tuples: `8`;
  - distinct domain-valid fictional names: `8`;
  - domain-valid exact seed rows: `8`;
  - unchanged collision rows: `2`;
  - unchanged unrelated row: `1`.
- A human-authorized correction restored the previously approved letter-only
  fictional-name vocabulary after the live check detected an unexpected
  digit-bearing external change in the script. No other seed behavior changed.

## T054-T057 - final cross-cutting verification

- Historical artifact command:
  `git diff --exit-code -- specs/001-municipality-registration-retrieval specs/002-retrieve-municipality-by-code`
  - Result: **PASS** with no output.
- Cumulative contract command: `./mvnw -Dtest=MunicipalityScopeTest test`
  - Result: **PASS** — `3` tests, `0` failures, `0` errors, `0` skipped.
- Final prescribed commands:
  - `./mvnw clean test`: **PASS** — `148` tests, `0` failures, `0` errors,
    `0` skipped.
  - `git diff --check`: **PASS**.
- Diff review:
  - no dependency change in `pom.xml`;
  - no new or modified file under `src/main/resources/db/migration/`; the only
    migration remains `V1__create_municipality.sql`;
  - listing controller/service/repository paths issue reads only; repository
    writes remain limited to the pre-existing registration service;
  - production errors retain the generic listing detail and do not echo raw
    `codePrefix`, `nameContains`, `sort`, page, SQL, or secret test values;
  - filter values use Hibernate bound expressions and the reviewed listing
    scope contains no unrelated refactor;
  - no credential or private-key material is present in the repository;
    ephemeral live-verification keys were created only under ignored
    `target/`, which `./mvnw clean test` removed.
- Branch/HEAD:
  - branch: `learning/spec-kit-from-scratch`
  - current `HEAD`: `bc149159782b365fbfa93d7ce9f21d26306e3aa4`
  - T001 baseline: the same branch and `HEAD`.
- FR-039 review confirmed no task executed `git commit` or `git push`; both
  remain prohibited unless separately authorized.

## Completion

Feature 003 tasks T001-T057 are implemented and verified. No task after T057
exists. The disposable PostgreSQL container and live application process were
stopped after verification. No commit or push was performed.

## Human acceptance testing

Human acceptance testing was performed on 2026-12-19 using Bruno 4.4.0 against
the locally running Spring Boot application and PostgreSQL database. The
database contained 101 municipalities: one pre-existing municipality and 100
generated seed municipalities.

This section records human-executed Bruno verification and is distinct from the
automated and agent-executed verification evidence above.

All nine manual acceptance scenarios passed:

1. Default pagination: HTTP 200, page 0, size 20, `totalElements` 101,
   `totalPages` 6.
2. Custom pagination: HTTP 200, page 2, size 5, `totalElements` 101,
   `totalPages` 21.
3. Explicit ascending and descending code sorting.
4. Multi-field sorting: name descending, code ascending, including deterministic
   ordering of identical names.
5. Case-insensitive filtering using `codePrefix=cm` and
   `nameContains=haven`: 16 matching municipalities.
6. Combined pagination, multi-field sorting, and filtering: page 1, size 3,
   `totalElements` 16, `totalPages` 6.
7. Out-of-range pagination: HTTP 200, empty content, and preserved pagination
   metadata.
8. Invalid `size=101`: HTTP 400, `INVALID_REQUEST`, and a sanitized error
   response.
9. Security:
   - no authentication: HTTP 401, `UNAUTHENTICATED`;
   - READER token: HTTP 200;
   - ADMIN token: HTTP 200.

No functional defect was identified during human acceptance testing. No
additional human acceptance scenarios are claimed.
