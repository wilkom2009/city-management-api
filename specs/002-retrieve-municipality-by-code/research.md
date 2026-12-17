# Research: Retrieve Municipality by Business Code

## Decisions

### Reuse one Municipality code invariant

- **Decision**: Reuse `Municipality.isValidCode` and the record's existing trim-then-uppercase behavior. Expose a small normalization operation on `Municipality` and use it both during construction and retrieval; do not add a separate code type.
- **Rationale**: Registration and lookup must accept exactly the same inputs and produce the same canonical value. One domain-owned operation prevents duplicated validation and drift.
- **Alternatives considered**: Duplicate normalization in the retrieval service (risks divergence); construct a new Municipality to normalize a path value (requires unrelated UUID/name data and is semantically misleading); use database case-insensitive matching (changes database semantics and duplicates the approved uppercase-storage rule).

### Query the existing unique code column

- **Decision**: Add a derived Spring Data query such as `findByCode(String normalizedCode)` to the existing repository and call it with the canonical uppercase value.
- **Rationale**: The PostgreSQL `municipality_code_unique` constraint already supplies exact canonical uniqueness and an index. It is the simplest indexed exact lookup and requires no migration.
- **Alternatives considered**: Load all records and filter (unbounded and unnecessary); add a case-insensitive functional index (unneeded because all stored codes are canonical); add a second code table (duplicates state and violates YAGNI).

### Extend the current retrieval flow

- **Decision**: Add `retrieveByCode(String)` to `MunicipalityRetrievalService`, map found entities with `MunicipalityMapper`, and throw the existing `MunicipalityNotFoundException` for a valid but absent normalized code.
- **Rationale**: The service, mapper, and not-found semantics already represent Municipality retrieval. This avoids a parallel application flow.
- **Alternatives considered**: Controller-to-repository access (bypasses layering); a new retrieval abstraction (not justified by two lookup methods); a new response DTO (the approved output is identical).

### Distinguish invalid from unknown codes with a feature exception

- **Decision**: Add `InvalidMunicipalityCodeException` in `municipality.application.exception`, translate it in the global handler to HTTP 400 and `INVALID_MUNICIPALITY_CODE`, and reuse `MunicipalityNotFoundException` for valid unknown codes.
- **Rationale**: This preserves existing sanitized Problem Detail handling and gives clients the approved distinction without globally treating arbitrary `IllegalArgumentException` values as invalid municipality codes.
- **Alternatives considered**: Catch all `IllegalArgumentException` in the global handler (could misclassify unrelated bugs); use request-body validation metadata (the code is a path variable); return 404 for invalid codes (contradicts the contract).

### Preserve route specificity and UUID behavior

- **Decision**: Add `@GetMapping("/by-code/{code}")` alongside `@GetMapping("/{id}")`.
- **Rationale**: A complete two-segment path selects the more specific code route, while `/api/v1/municipalities/by-code` continues to match the one-segment UUID route and fails UUID conversion with `INVALID_MUNICIPALITY_ID`.
- **Alternatives considered**: Changing the UUID route pattern to enforce a UUID regex (would alter feature 001's framework-level conversion/error path); making the code segment optional (would allow the missing-segment path to reach code validation and violate the spec).

### Apply an exact security matcher

- **Decision**: Authorize `GET /api/v1/municipalities/by-code/*` with ADMIN or READER, retaining the existing one-segment matcher and deny-by-default catch-all.
- **Rationale**: The current `/*` matcher does not represent the approved two-segment code path. An exact new matcher adds access only where approved and preserves other-denied scope.
- **Alternatives considered**: A broad `/api/v1/municipalities/**` grant (could authorize future or excluded operations); method-level authorization (unnecessary given the existing centralized policy); public access for normalization or not-found checks (discloses municipality behavior).

### Keep the data model and persistence schema unchanged

- **Decision**: Make no data-model, entity, or migration change.
- **Rationale**: UUID, canonical unique code, and name already exist with the required invariants. Lookup is read-only and requires no state transition.
- **Alternatives considered**: Add a lookup table/cache (not justified); add another index on an already unique column (redundant).

### Update the cumulative route contract test

- **Decision**: Make feature 002's OpenAPI document the cumulative public contract, update the existing route-scope assertion to prove feature 001 remains a subset and the cumulative routes match the controller, and preserve the feature 001 contract file unchanged.
- **Rationale**: The implementation exposes one cumulative set of endpoints. Keeping a feature-001-only exact-route test would fail for the approved addition even though feature 001 behavior is preserved.
- **Alternatives considered**: Disable or weaken route-scope checks (loses contract enforcement); duplicate a competing complete API contract (creates ownership ambiguity); rewrite the feature 001 contract to include feature 002 (changes an approved historical artifact).

## Direct and Indirect Impact Summary

| Area | Direct impact | Indirect regression risk |
|---|---|---|
| Domain | Reuse/expose canonical code normalization | Registration behavior must remain byte-for-byte equivalent for accepted and rejected codes |
| Persistence | Add exact repository lookup by normalized code | Existing registration uniqueness and entity mapping must remain unchanged |
| Application | Add code retrieval and invalid-code exception | UUID not-found and response mapping must still use the same service/mapper |
| API | Add one GET route and one error code | Spring route selection and `by-code` UUID conversion behavior must be explicitly tested |
| Security | Add one exact ADMIN/READER route | New matcher must not broaden registration or excluded operations |
| Tests | Extend domain, service, persistence, API, error, scope, and security coverage | Feature 001 test suite and its OpenAPI contract remain passing and unchanged |

## Technical Unknowns

No feature-level or implementation-choice `NEEDS CLARIFICATION` items remain. All technologies, runtime behavior, and error/security conventions are established by the approved specification and existing codebase.
