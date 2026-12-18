# Feature Specification: Paginated Municipality Listing

**Feature Branch**: `learning/spec-kit-from-scratch`

**Created**: 2026-12-18

**Status**: Approved

**Human Approval**: Functional specification explicitly approved on 2026-12-19. This
approval authorizes the planning artifacts only; implementation remains unauthorized
until the revised analysis gate passes and a separate implementation request is given.

**Input**: User description: "Revise feature 003 to support complete basic pagination, dynamic sorting and filtering. Allow code and name sorting in ascending or descending order with multiple criteria and deterministic ties. Default to code ascending. Reject unsupported fields, invalid directions and malformed sort parameters. Add case-insensitive code-prefix and name-substring filters with AND semantics and literal matching, with pagination metadata based on filtered results. Preserve the approved pagination, security, seed, and features 001 and 002 behavior. Keep the functional specification implementation-independent."

## Approved API Scope Extension

- The collection endpoint is `GET /api/v1/municipalities`.
- This feature adds listing, pagination, sorting, and two optional filters to the municipality scope without changing the approved municipality registration, UUID-based retrieval, or business-code retrieval contracts.
- Pagination is zero-based and accepts `page` and `size` query parameters.
- Sorting accepts repeated `sort` values in `field,direction` form. Supported fields are `code` and `name`; supported directions are `asc` and `desc`.
- Optional filters are `codePrefix` for a case-insensitive business-code prefix and `nameContains` for a case-insensitive name substring.
- The endpoint returns municipality content plus `page`, `size`, `totalElements`, and `totalPages`.
- Error responses reuse the existing sanitized application error shape and security behavior.
- The local seed artifact is an explicitly invoked development script, not a database migration and not part of application startup.
- The requested offset (`page × size`) MUST be no greater than 2,147,483,647; requests exceeding that bound are invalid even when `page` itself is an integer.
- `page`, `size`, `codePrefix`, and `nameContains` may each occur at most once. `sort` may occur multiple times in priority order, but each supported field may occur at most once across those values.
- If `sort` is omitted, the only ordering is code ascending. An explicitly empty `sort` value is malformed. For supplied criteria, code ascending is appended only when code is not already present.

## Clarifications

### Session 2026-12-18

- Q: How should the seed behave when a deterministic fictional municipality candidate collides with an existing municipality code? → A: Skip colliding candidates and continue deterministically until at least N eligible fictional records are available.
- Q: Should sort directions accept any letter case, or only the exact lowercase tokens `asc` and `desc`? → A: Accept `asc` and `desc` case-insensitively.
- Q: How should whitespace-only values for `codePrefix` or `nameContains` be handled? → A: Treat omitted, empty, and whitespace-only values as no filter.
- Q: What should N mean across seed runs with different requested counts? → A: N is the minimum total of eligible fictional seed records, while existing seed records are retained.
- Q: What comparison rule should case-insensitive municipality-name sorting use across environments? → A: Use the active environment's configured locale/collation.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Retrieve and page the municipality collection (Priority: P1)

An ADMIN or READER retrieves a stable, bounded page of municipalities and sees enough metadata to understand the collection and navigate it.

**Why this priority**: Collection retrieval is the primary capability and enables users to browse municipalities they are already authorized to access.

**Independent Test**: With a known set of municipalities, retrieve one or more pages as each permitted role and verify records, default order, and metadata.

**Acceptance Scenarios**:

1. **Given** more than 20 registered municipalities, **When** an ADMIN requests the collection without pagination parameters, **Then** the response contains page 0, size 20, the first 20 municipalities in ascending business-code order, and accurate collection metadata.
2. **Given** registered municipalities, **When** a READER requests a valid `page` and `size`, **Then** the response contains exactly the requested page, bounded by the available records, with each municipality's UUID, normalized business code, and name.
3. **Given** a response containing multiple municipalities, **When** users compare the results across repeated requests with the same page values and unchanged data, **Then** the content order is identical and strictly follows ascending business code.
4. **Given** a collection with 45 municipalities, **When** an authorized user requests page 2 with size 20, **Then** the response contains five municipalities and reports `page` 2, `size` 20, `totalElements` 45, and `totalPages` 3.
5. **Given** no registered municipalities, **When** an authorized user requests the collection, **Then** the response is successful with empty content, the requested page and size, `totalElements` 0, and `totalPages` 0.

---

### User Story 2 - Sort municipalities dynamically (Priority: P2)

An ADMIN or READER orders the municipality collection by code or name, in either direction, and can combine multiple sort criteria in priority order.

**Why this priority**: Dynamic ordering lets authorized users view the same municipality data in the sequence most useful for their task.

**Independent Test**: Request every supported field and direction, then combine name and code criteria against records containing equal values.

**Acceptance Scenarios**:

1. **Given** sorting is omitted, **When** an authorized user requests the collection, **Then** municipalities are ordered by code ascending.
2. **Given** municipalities with distinct names and codes, **When** an authorized user sorts by code descending, **Then** the content follows descending business-code order.
3. **Given** municipalities with distinct names and codes, **When** an authorized user sorts by name ascending or descending, **Then** the content follows the requested case-insensitive name order.
4. **Given** repeated sort criteria for name descending followed by code ascending, **When** an authorized user requests that ordering, **Then** name is the primary criterion and code is the secondary criterion.
5. **Given** municipalities with equal names and a request to sort by name only, **When** the response is produced, **Then** equal-name records are ordered by code ascending and repeated requests over unchanged data have the same order.
6. **Given** a supported direction using any letter case, **When** an authorized user requests the collection, **Then** the request applies that direction.
7. **Given** an unsupported sort field, an invalid direction, or a malformed sort criterion, **When** an authorized user requests the collection, **Then** the request returns HTTP 400 using the existing sanitized error conventions.
8. **Given** repeated sort criteria for the same field, **When** an authorized user requests the collection, **Then** the request returns HTTP 400 rather than applying conflicting or redundant ordering.

---

### User Story 3 - Filter municipalities by code and name (Priority: P3)

An ADMIN or READER narrows the collection with an optional case-insensitive code prefix, an optional case-insensitive name substring, or both filters together.

**Why this priority**: Focused collection access reduces the amount of data users must inspect while retaining the established municipality scope.

**Independent Test**: Apply each filter separately and together to domain-valid records with mixed letter case. Use `%` and `_` only in filter values and verify they match literally without broadening results.

**Acceptance Scenarios**:

1. **Given** municipalities whose codes include `ALPHA1` and `ALPHA2`, **When** an authorized user supplies a `codePrefix` value of `alpha`, **Then** both municipalities are included and case differences do not affect the match.
2. **Given** municipalities with names containing `River`, `river`, and `Riverside`, **When** an authorized user supplies a `nameContains` value of `RIVER`, **Then** all three municipalities are included.
3. **Given** both `codePrefix` and `nameContains`, **When** an authorized user requests the collection, **Then** a municipality is included only when it satisfies both filters.
4. **Given** domain-valid municipalities with codes `ALPHA1` and `ALPHA2` and names `River Town` and `Riverside`, **When** an authorized user supplies `codePrefix=ALPHA%`, `nameContains=River%`, or `nameContains=River_`, **Then** none of those filters treats `%` or `_` as a wildcard and no municipality is returned by that filter.
5. **Given** filters matching 5 of 45 municipalities, **When** an authorized user requests size 20, **Then** the response reports `totalElements` 5 and `totalPages` 1.
6. **Given** a valid filter combination with no matching municipalities, **When** an authorized user requests the collection, **Then** the request succeeds with empty content and metadata based on the empty filtered set.
7. **Given** an omitted, empty, or whitespace-only filter value, **When** an authorized user requests the collection, **Then** that filter is not applied and all other filters remain active.

---

### User Story 4 - Combine pagination, sorting, filtering, and validation (Priority: P4)

An ADMIN or READER receives predictable outcomes when pagination, sorting, and filtering controls are combined, including default, out-of-range, malformed, and unsupported values, without exposing internal details.

**Why this priority**: Stable combined behavior makes all collection controls predictable and safe to use together.

**Independent Test**: Combine valid and invalid pagination, sorting, and filtering values and verify the response status, order, content, and filtered metadata.

**Acceptance Scenarios**:

1. **Given** valid collection data, **When** an authorized user omits `page`, **Then** page 0 is used.
2. **Given** valid collection data, **When** an authorized user omits `size`, **Then** size 20 is used.
3. **Given** 45 municipalities, **When** an authorized user requests page 3 with size 20, **Then** the request succeeds with empty content and metadata showing the requested page, size 20, totalElements 45, and totalPages 3.
4. **Given** `page` is -1, **When** an authorized user requests the collection, **Then** the system returns HTTP 400.
5. **Given** `size` is 0 or 101, **When** an authorized user requests the collection, **Then** the system returns HTTP 400.
6. **Given** a pagination parameter is missing a usable value, non-integer, or otherwise malformed, **When** an authorized user requests the collection, **Then** the system returns HTTP 400 using the existing sanitized error conventions.
7. **Given** unauthorized access, **When** pagination parameters are invalid, **Then** the existing security behavior remains authoritative and municipality data is not disclosed.
8. **Given** multiple filters, multiple sort criteria, and valid pagination values, **When** an authorized user requests the collection, **Then** filtering is applied before pagination, the filtered records follow all requested sort criteria, and metadata describes only the filtered set.
9. **Given** a valid page at or beyond the filtered result's `totalPages`, **When** an authorized user requests the page, **Then** the response is HTTP 200 with empty content and accurate filtered metadata.
10. **Given** the requested offset exceeds 2,147,483,647, **When** an authorized user requests the collection, **Then** the request returns HTTP 400 with sanitized `INVALID_REQUEST` before municipality data is queried.
11. **Given** an offset at the supported maximum, **When** an authorized user requests that page, **Then** the request is valid and follows the normal empty-page and metadata rules.

---

### User Story 5 - Seed fictional municipalities for local verification (Priority: P5)

A developer can explicitly request that at least N fictional municipalities be available for local development and manual verification, repeat the command safely, and retain all previously stored municipality data.

**Why this priority**: A repeatable local dataset makes page navigation and ordering behavior practical to verify without affecting existing records.

**Independent Test**: Run the seed with a chosen N in an environment containing existing data, verify at least N eligible fictional records are available, rerun with the same parameters, and verify no records were deleted, overwritten, or duplicated by the second run.

**Acceptance Scenarios**:

1. **Given** a local PostgreSQL environment with or without existing municipalities, **When** a developer explicitly runs the seed with a valid N, **Then** at least N eligible fictional, valid municipalities are available for pagination verification, unless the finite candidate namespace is exhausted, in which case the run fails explicitly without claiming success.
2. **Given** the seed has already completed for the same N, **When** it is run again with the same parameters, **Then** the same intended dataset remains present and no duplicate fictional records are added.
3. **Given** pre-existing municipality records, including possible records outside the fictional seed set, **When** the seed runs or reruns, **Then** it does not delete or overwrite any existing record.
4. **Given** deterministic seed candidates collide with pre-existing municipality codes or UUIDs, **When** the developer runs the seed, **Then** a candidate counts as previously seeded only when its deterministic UUID, code, and name all match; other collisions are skipped and later candidates are tried.
5. **Given** the seed artifact is present in the repository, **When** the application starts or a database migration sequence runs, **Then** the seed does not execute automatically.
6. **Given** an earlier seed run retained more than the newly requested N eligible fictional records, **When** a developer reruns the seed with that smaller N, **Then** all earlier records remain and no records are deleted.

---

### User Story 6 - Preserve existing municipality capabilities (Priority: P6)

Existing registration, UUID retrieval, and business-code retrieval continue to work with their approved validation, authorization, and response behavior.

**Why this priority**: The listing endpoint must extend the cumulative API rather than regress established workflows.

**Independent Test**: Re-run the externally observable acceptance cases for features 001 and 002 alongside listing requests.

**Acceptance Scenarios**:

1. **Given** the approved feature 001 workflows, **When** feature 003 is present, **Then** municipality registration and UUID-based retrieval retain their existing behavior.
2. **Given** the approved feature 002 workflows, **When** feature 003 is present, **Then** municipality retrieval by business code retains its existing route and valid/invalid/not-found outcomes.
3. **Given** a user without valid authentication, **When** they request the collection endpoint, **Then** access is denied and no municipality data is disclosed.
4. **Given** an authenticated user lacking both ADMIN and READER roles, **When** they request the collection endpoint, **Then** access is denied and no municipality data is disclosed.
5. **Given** any successful or unsuccessful collection request, **When** the request completes, **Then** municipality data is unchanged.

### Edge Cases

- A page index of 0 is valid; negative page indexes are invalid.
- The page index and size MUST produce an offset (`page × size`) no greater than 2,147,483,647. An otherwise integer-valued page whose offset exceeds this limit is invalid and returns sanitized HTTP 400 `INVALID_REQUEST`.
- A size of 1 and a size of 100 are valid; values outside that inclusive range are invalid.
- Blank, fractional, non-numeric, or otherwise malformed pagination values return HTTP 400 rather than being silently corrected.
- A requested page at or beyond `totalPages` is successful and has empty content when the pagination values themselves are valid.
- `totalPages` is 0 for an empty collection and otherwise the ceiling of `totalElements` divided by `size`.
- If no sort criteria are supplied, municipalities are ordered by code ascending.
- An omitted `sort` uses code ascending; an explicitly blank `sort` value is malformed.
- Sort criteria are evaluated in supplied order, and only `code` and `name` are valid fields. Each field may occur no more than once in a request.
- `page`, `size`, `codePrefix`, and `nameContains` are single-valued parameters; repeating any of them is invalid, even if the repeated values are identical. Repeated `sort` values are the supported way to supply ordered criteria.
- Supported sort directions are case-insensitive; only values equivalent to `asc` or `desc` are valid.
- A sort criterion missing its field or direction, containing extra delimiters, using an unsupported field, or using a direction other than a case-insensitive form of `asc` or `desc` returns HTTP 400.
- Name filtering is case-insensitive. Name ordering is case-insensitive and uses the active environment's configured locale/collation; code ordering uses the normalized business code.
- Equal values use ascending code as a deterministic final tie-breaker when code has not already determined the order.
- Code-prefix and name-substring filters are optional, case-insensitive, and combined with AND semantics.
- Omitted, empty, and whitespace-only filter values act as no filter; other values are matched unchanged and literally.
- `%` and `_` are literal characters in filter values, not wildcard controls.
- Metadata is computed from the set after all filters are applied and before the requested page is selected.
- Out-of-range pages are evaluated after filtering, so a page can be successful but empty even when the unfiltered collection has more records.
- Filters outside the two approved fields, full-text search, dynamic filtering of arbitrary fields, and cursor-based pagination are not part of this feature.
- Repeated listing requests over unchanged data return stable record ordering.
- A seed run must leave unrelated pre-existing records untouched and must be safe to repeat without creating duplicates.
- A seed run recognizes a prior seed record only when its deterministic UUID, code, and name all match. It must leave unrelated pre-existing records untouched and be safe to repeat without creating duplicates.
- The deterministic candidate namespace is finite. If it is exhausted before at least N exact seed records exist, the script must fail explicitly with an error outcome and must not report success.
- The seed request parameter must reject values that cannot represent a valid non-negative record count.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST allow authenticated ADMIN and READER users to retrieve a paginated collection of municipalities through `GET /api/v1/municipalities`.
- **FR-002**: The system MUST deny the collection endpoint to unauthenticated users and to authenticated users lacking both ADMIN and READER roles, without disclosing municipality data.
- **FR-003**: The `page` parameter MUST be zero-based and MUST default to 0 when omitted.
- **FR-004**: The `size` parameter MUST default to 20 when omitted.
- **FR-005**: The system MUST accept page values greater than or equal to 0 only when the requested offset (`page × size`) is no greater than 2,147,483,647; negative, malformed, or unsupported-offset requests MUST return HTTP 400.
- **FR-006**: The system MUST accept size values from 1 through 100 inclusive and return HTTP 400 for values outside that range or for malformed size values.
- **FR-007**: Invalid pagination and sorting parameters MUST use the existing sanitized error response convention.
- **FR-008**: If no sort criteria are supplied, the collection MUST be ordered by normalized municipality business code ascending.
- **FR-009**: The system MUST support sorting by municipality business code and name.
- **FR-010**: Each supported sort field MUST accept ascending (`asc`) and descending (`desc`) directions case-insensitively.
- **FR-011**: The system MUST accept multiple sort criteria in their supplied priority order, with each supported field occurring no more than once.
- **FR-012**: A sort criterion MUST use `field,direction` form; blank, incomplete, extra-component, or otherwise malformed criteria MUST return HTTP 400.
- **FR-013**: A sort field other than `code` or `name` MUST return HTTP 400.
- **FR-014**: A direction other than a case-insensitive form of `asc` or `desc` MUST return HTTP 400.
- **FR-015**: Name sorting MUST be case-insensitive and MUST use the active environment's configured locale/collation.
- **FR-016**: When supplied sort criteria do not include code, results equal under all requested criteria MUST be ordered by business code ascending to provide deterministic ordering. When no criteria are supplied, code ascending is the complete default order.
- **FR-017**: The `codePrefix` filter MUST be optional. Omitted, empty, and whitespace-only values MUST apply no filter; every other supplied value MUST be matched unchanged as a case-insensitive business-code prefix.
- **FR-018**: The `nameContains` filter MUST be optional. Omitted, empty, and whitespace-only values MUST apply no filter; every other supplied value MUST be matched unchanged as a case-insensitive municipality-name substring.
- **FR-019**: When both filters are supplied, a municipality MUST satisfy both filters to be included.
- **FR-020**: Filter matching MUST treat every filter character, including `%` and `_`, literally rather than as a client-controlled wildcard.
- **FR-021**: Sorting and filtering MUST be applied consistently before the requested page is selected.
- **FR-022**: Each municipality in collection content MUST contain the same identifier, normalized business code, and name exposed by the existing municipality retrieval contracts.
- **FR-023**: Every successful collection response MUST include content and the pagination metadata fields `page`, `size`, `totalElements`, and `totalPages`.
- **FR-024**: `totalElements` MUST report the number of municipalities remaining after all supplied filters, independent of the requested page.
- **FR-025**: `totalPages` MUST be 0 when the filtered result set is empty and otherwise MUST equal the ceiling of the filtered `totalElements` divided by `size`.
- **FR-026**: A valid out-of-range page request MUST return HTTP 200 with empty content and accurate filtered-result metadata; it MUST NOT be treated as a missing resource.
- **FR-027**: An empty filtered or unfiltered collection MUST return HTTP 200 with an empty content collection.
- **FR-028**: Pagination, sorting, and filtering parameters MUST be usable together in one request.
- **FR-029**: Collection requests MUST NOT create, update, or delete municipality records.
- **FR-030**: Existing authentication, role mapping, authorization, and sanitized error behavior from features 001 and 002 MUST remain unchanged.
- **FR-031**: Existing municipality registration, UUID-based retrieval, and business-code retrieval MUST retain their approved routes, validation, response contracts, and outcomes.
- **FR-032**: The feature MUST NOT provide filters for arbitrary fields, full-text search, cursor-based pagination, municipality updates, deletion, or internal user management.
- **FR-033**: A parameterized local-development seed script MUST accept N as a non-negative record count and ensure at least N eligible fictional municipalities with valid municipality codes and names are available for manual pagination, sorting, and filtering verification.
- **FR-034**: Repeating the seed with the same parameter MUST be idempotent: it MUST NOT create duplicate intended fictional records, and it MUST NOT delete or overwrite any municipality that existed before or was created by an earlier seed run.
- **FR-035**: The seed MUST skip any deterministic candidate that collides with an existing municipality code or UUID unless the complete deterministic UUID/code/name tuple already exists, continue through later candidates until at least N eligible fictional records are available, and MUST NOT rely on destructive data operations.
- **FR-036**: The seed MUST be maintained as a PostgreSQL seed script outside the database migration sequence.
- **FR-037**: The seed MUST execute only when explicitly invoked by a developer; application startup and database migration must not invoke it.
- **FR-038**: Historical specification, planning, task, contract, and checklist artifacts for features 001 and 002 MUST remain unchanged.
- **FR-039**: Work for this feature MUST remain on the current Git branch, and specification generation MUST not commit or push any changes.
- **FR-040**: A seed candidate MUST be considered previously seeded only when its deterministic UUID, code, and name all match. If the finite candidate namespace is exhausted before at least N such eligible records exist, the seed MUST fail explicitly and MUST NOT claim success.

### Key Entities *(include if feature involves data)*

- **Municipality**: An existing registered record containing an immutable UUID, normalized unique business code, and name.
- **Municipality Page**: One requested slice of the filtered and ordered municipality collection, including content and metadata describing page position and filtered collection size.
- **Sort Criterion**: An ordered pairing of an approved municipality field (`code` or `name`) and direction (`asc` or `desc`).
- **Municipality Filters**: Optional code-prefix and name-substring conditions that reduce the collection before pagination.
- **Fictional Municipality Seed Set**: A repeatable local-development set containing at least the requested count of valid fictional municipalities without altering unrelated records.
- **Authorized user**: An authenticated ADMIN or READER permitted to retrieve any municipality record.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In 100% of authorized collection acceptance cases without sorting parameters, response records are in ascending business-code order and repeated requests over unchanged data produce the same order.
- **SC-002**: Requests that omit pagination parameters consistently return page 0 with size 20.
- **SC-003**: All tested valid size boundaries (1 and 100) and page 0 with supported offsets succeed; all tested page values below 0, offsets above 2,147,483,647, and size values below 1 or above 100 return HTTP 400.
- **SC-004**: All tested out-of-range pages with otherwise valid parameters return HTTP 200, empty content, and accurate `page`, `size`, `totalElements`, and `totalPages`.
- **SC-005**: Every tested successful response reports a content count no greater than `size` and metadata that matches the known dataset.
- **SC-006**: All tested `code` and `name` sort requests produce the requested direction under the active environment's configured locale/collation, multiple criteria apply in supplied priority order, and equal values retain deterministic code-ascending order.
- **SC-007**: All tested unsupported sort fields, invalid directions, and malformed sorting criteria return HTTP 400 without internal details.
- **SC-008**: Case-insensitive prefix and substring filter cases return 100% of and only the known matching records, including cases with mixed letter case.
- **SC-009**: With domain-valid municipality fixtures, `%` and `_` supplied in filter values are treated literally in 100% of tested cases and expose no broader records.
- **SC-010**: When both filters are supplied, 100% of included records satisfy both conditions and all known records meeting both conditions are included.
- **SC-011**: For every tested filter and combined-control request, `totalElements` and `totalPages` match the filtered result set, and page content is selected after filtering and sorting.
- **SC-012**: 100% of unauthenticated or unauthorized collection requests are denied without municipality details, while all ADMIN and READER acceptance cases succeed.
- **SC-013**: 100% of approved regression acceptance cases for feature 001 registration and UUID retrieval and feature 002 code retrieval continue to pass unchanged.
- **SC-014**: A developer can seed each tested valid N when the finite candidate namespace has sufficient uncollided candidates, rerun it for the same N, and observe at least N exact UUID/code/name seed records with no duplicate seed records, no deleted existing records, and no overwritten existing records. Exhaustion returns an explicit failure, never success.
- **SC-015**: Application startup and migration verification show zero automatic seed executions because the seed is explicitly invoked and is outside the migration sequence.
- **SC-016**: Every tested collection request leaves the municipality record count and record values unchanged.

## Assumptions

- The approved routes, authentication model, exact ADMIN and READER authority rules, municipality representation, business-code validation and normalization, and sanitized error conventions from features 001 and 002 are authoritative.
- `page` and `size` are single integer query parameters. Blank, duplicated, fractional, non-numeric, out-of-range, or unsupported-offset values are invalid.
- `codePrefix` and `nameContains` are also single-valued; duplicates are invalid. Multiple `sort` values are accepted in request order, each value contains exactly one approved field and direction separated by one comma, and duplicate fields across criteria are invalid. No criteria means code ascending; a present but blank criterion is malformed.
- Sort field names use the exact public values `code` and `name`; sort directions are interpreted case-insensitively from `asc` and `desc`.
- Omitted, empty, and whitespace-only filter values act as no filter for that field; non-blank values are matched unchanged, literally, and case-insensitively.
- A municipality's normalized business code is unique, so it provides a deterministic ascending order without a secondary sort key.
- A code-ascending final tie-breaker is appended only when requested criteria omit code. No sort uses code ascending as its complete default order; if code is explicitly present, its requested direction is retained.
- N is a minimum total of eligible fictional seed records, not a command to reduce an earlier retained seed set. A seed value of N = 0 is valid and leaves data unchanged; positive values are accepted within limits supportable by the local environment.
- A deterministic seed record is recognized only by the exact UUID/code/name tuple. Seed collision avoidance MUST skip any non-matching UUID or code collision and continue through later candidates until at least N exact seed records are available, while never updating an existing record. Namespace exhaustion MUST fail explicitly without claiming success.
- Feature artifacts do not require implementation or execution of the seed during specification; the seed itself will be delivered only in a later approved implementation phase.
