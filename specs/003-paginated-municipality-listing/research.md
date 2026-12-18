# Research: Paginated Municipality Listing

## Decisions

### Use native sorted Spring Data offset pagination

- **Decision**: Build a sorted `PageRequest` from validated integer `page` and `size`, pass it as `Pageable`, and return a Spring Data `Page`. Use `Sort.Order.ignoreCase()` for name criteria and direct `Sort.Order` for normalized code criteria.
- **Rationale**: Spring Data Commons 4.2.0 and Spring Data JPA 4.2.0 provide page semantics, count query, database sorting, content slicing, and `Page` metadata without custom pagination. Installed Spring Data JPA source confirms `SimpleJpaRepository.findAll(Example, Pageable)` and `findAll(Specification, Pageable)` both use pageable sorting. Its `QueryUtils.toJpaOrder` converts `ignoreCase()` for a String property into `CriteriaBuilder.lower(property)` and applies requested direction. A JPA-backed `Page` preserves the requested page and size for a valid out-of-range page while returning empty content and metadata for the filtered set.
- **Alternatives considered**: Custom offset/limit calculations or response metadata (duplicates tested framework behavior); `Slice` (does not provide the approved `totalElements` and `totalPages`); in-memory pagination (loads unbounded rows and cannot meet database-side filtering/sorting).

### Enforce JPA's integer first-result bound

- **Decision**: Parse `page` and `size` into their supported integer ranges and accept the request only if its computed offset is at most `Integer.MAX_VALUE` (2,147,483,647). Validate safely with `page <= Integer.MAX_VALUE / size` after validating positive `size`, or equivalent checked arithmetic; return sanitized HTTP 400 `INVALID_REQUEST` before repository execution when the bound is exceeded.
- **Rationale**: `Pageable.getOffset()` returns a `long`, but Spring Data JPA 4.2.0 `SimpleJpaRepository.readPage` calls `PageableUtils.getOffsetAsInteger(pageable)` before `Query.setFirstResult`. The installed `PageableUtils` source explicitly throws `InvalidDataAccessApiUsageException` when the offset exceeds `Integer.MAX_VALUE`. Letting that exception escape would incorrectly turn an invalid query into a server error. The cross-parameter offset bound also prevents multiplication overflow and ensures requests fail consistently before database access.
- **Examples**: With `size=100`, `page=21474836` has offset 2,147,483,600 and is valid, while `page=21474837` has offset 2,147,483,700 and returns 400. With `size=1`, `page=2147483647` is the maximum valid page.
- **Alternatives considered**: Rely on Spring Data's offset conversion exception (wrong status and too late); clamp to the last supported offset (changes requested page semantics); only constrain `page` to int range while ignoring `size` (does not protect the JPA offset).

### Use a filtering-only JPA Specification

- **Decision**: Add `JpaSpecificationExecutor` to the existing repository and use a Municipality-specific Specification only for the two optional filter predicates. Combine active predicates with AND, apply database `lower` to the column and bound filter text, and escape `\`, `%`, and `_` before constructing `LIKE` patterns. Keep ordering out of the Specification.
- **Rationale**: The Specification preserves database-side literal filtering and uses the active database's lowercase/collation behavior for both sides. Spring Data's sorted `PageRequest` already supports all approved orderings, including case-insensitive name order and code tie-breaks, so duplicating sort construction in Criteria is unnecessary. `JpaSpecificationExecutor.findAll(specification, pageable)` supplies filtered content and count.
- **Alternatives considered**: Hard-coded combinations of derived repository methods (four filter combinations and repeated sort combinations); JPQL with dynamically concatenated field names (duplicates grammar and risks unsafe ordering); in-memory filtering/sorting (forbidden and unbounded).

### Reassess Query by Example

- **Decision**: Query by Example is technically capable of expressing the filter shapes, but use the filtering-only Specification to guarantee that filter value case conversion uses the database's active lowercase/collation behavior.
- **Rationale**: Installed Spring Data JPA 4.2.0 `QueryByExamplePredicateBuilder` supports field-specific `STARTING` and `CONTAINING` matchers, combines them with AND under `matchingAll()`, and escapes LIKE metacharacters with its configured `EscapeCharacter`. However, for an ignored-case probe it lowers the entity expression in SQL and calls Java `String.toLowerCase()` on the bound probe value. The latter uses the JVM default locale, which can differ from the database locale/collation. A filtering-only Specification can lower both operands in SQL, avoiding that mismatch. For ordering, `Sort.Order.ignoreCase()` is supported and avoids a custom Criteria ordering implementation.
- **Alternatives considered**: Use QBE for filters and sorted `PageRequest` (simpler surface, but can mismatch JVM and database locale behavior for filter text); keep the prior Specification-owned ordering (works but duplicates the installed native pageable Sort capability); in-memory sorting/filtering (not compliant).

### Preserve supplied sort priority and deterministic ties

- **Decision**: Evaluate valid, non-duplicated sort fields exactly in repeated-parameter order. If no criterion is supplied, use only `code ASC`. If supplied criteria omit code, append `code ASC`; if code is present, preserve its requested direction and do not append a duplicate order.
- **Rationale**: This gives one deterministic meaning to omitted sort, preserves client priority, and avoids ambiguous repeated fields whose later occurrence could not affect ordering.
- **Alternatives considered**: Automatically prioritize code first (violates supplied priority); accept duplicate fields with contradictory directions (ambiguous/redundant); sort ties by UUID (not approved); append code regardless of its explicit requested direction.

### Parse raw multi-value query parameters at the HTTP boundary

- **Decision**: Bind the collection request as raw multi-value strings so omitted, blank, single, and repeated occurrences are distinguishable. `page`, `size`, `codePrefix`, and `nameContains` require zero or one occurrence; `sort` permits zero or more values, but each field (`code`, `name`) can appear at most once. An omitted sort applies `code ASC`; a present blank sort is malformed.
- **Rationale**: Direct integer or single-string conversion can hide duplicate values, empty-value behavior, or conversion defaults. The explicit boundary is needed to meet the duplicate and malformed-parameter contract. All parsing and offset validation occurs before service/repository access, and errors contain no raw values.
- **Alternatives considered**: Rely on `@RequestParam int` conversion (cannot express all duplicate behavior); accept the first/last duplicate (silently changes intent); reject repeated sort parameters entirely (contradicts multiple-criteria sorting).

### Resolve filter blanks without changing non-blank text

- **Decision**: Omitted, empty, and `String.isBlank` filter values become no predicate. Every non-blank string is retained unchanged, including surrounding whitespace, `%`, `_`, and `\`.
- **Rationale**: This matches the specification's distinction between blank/no-filter and literal non-blank matching.
- **Alternatives considered**: Trim all filter values (would alter approved non-blank literals); reject whitespace around values (would invent validation).

### Escape SQL LIKE metacharacters and bind values

- **Decision**: Escape `\` as `\\`, `%` as `\%`, and `_` as `\_`; use `CriteriaBuilder.like(..., escapeChar)` with bound pattern expressions. Build prefix patterns with a suffix `%` and substring patterns with `%` on both sides only after escaping client text.
- **Rationale**: Client-controlled metacharacters remain literal, while the framework-owned wildcards still provide the required prefix/substring semantics. Values are parameters rather than SQL fragments.
- **Alternatives considered**: `replace` with database-specific `ESCAPE` SQL (less portable and harder to type safely); reject `%`/`_` (violates literal-match requirement); unescaped `LIKE` (wildcard injection).

### Use the active database lower/collation behavior

- **Decision**: Apply `CriteriaBuilder.lower` to the stored `name` and to the bound filter pattern for case-insensitive comparison, and apply the same lower expression for name ordering. Leave normalized code ordering as a direct column expression.
- **Rationale**: Filter and name-sort behavior then follow the active PostgreSQL environment's configured lower/collation behavior, as required, instead of a Java locale rule that can disagree with the database.
- **Alternatives considered**: Java `String.toLowerCase` followed by direct repository storage comparison (moves a collation-sensitive operation outside the database and can diverge); force PostgreSQL `C`/ICU collation (changes environment semantics).

### Reuse the existing sanitized 400 shape

- **Decision**: Introduce a Municipality feature exception for invalid listing queries, handle it globally as `ApiErrorCode.INVALID_REQUEST`, and keep the detail generic. Do not reuse `INVALID_MUNICIPALITY_ID`, and do not expose raw parameter values or SQL.
- **Rationale**: The feature explicitly requests the existing sanitized convention, and `INVALID_REQUEST` is already the stable code for request syntax that cannot be understood. The existing type-mismatch handler has a UUID-specific contract and must remain unchanged.
- **Alternatives considered**: Add a new listing-specific error code (unneeded public-contract expansion); let conversion or SQL exceptions become 500 (violates request validation); map all method mismatches generically (would regress feature 001 invalid UUID behavior).

### Extend the exact security policy

- **Decision**: Add a method/path-specific matcher for collection GET with ADMIN or READER. Retain existing POST, by-code GET, UUID GET, and deny-by-default matchers.
- **Rationale**: The exact path is the smallest authorization expansion and keeps authentication/authorization ahead of validation or data access.
- **Alternatives considered**: Grant `/api/v1/municipalities/**` (broadens future or excluded scope); method security on only the handler (duplicates the established centralized pattern); anonymous access (forbidden).

### Add transient API and query types, not persistence state

- **Decision**: Reuse `MunicipalityResponse` for each item and add one page-response record. Add a validated immutable listing query in the existing application layer only if it materially keeps the service independent of HTTP multi-value containers.
- **Rationale**: A listing query is an application read input, and the response page is an API projection. Neither belongs in the entity or database.
- **Alternatives considered**: Pass raw query lists directly to the service (couples application logic to MVC conventions); persist sort/filter fields (would create false domain state); use a mutable DTO (weakens invariants and conflicts with Java-record convention).

### Seed independently and without destructive operations

- **Decision**: Add `scripts/seed-municipalities.sql`, outside `src/main/resources/db/migration`, invoked explicitly with a non-negative integer `seed_count`. Use the finite 100,000,000-code namespace `CM00000000` through `CM99999999`, with a valid fictional name. Derive the UUID deterministically as `md5('city-management-api:municipality-seed:' || code)::uuid`. Identify a previously seeded record only when all three deterministic values—UUID, code, and name—match. Use conflict-safe insert, skip UUID/code collisions that do not match that tuple, and continue until N exact candidates exist. If the namespace is exhausted first, raise an explicit SQL error/nonzero command result and do not emit a success outcome. Support an optional validated `seed_namespace_last_ordinal` psql variable for isolated exhaustion tests; when omitted it defaults to `99999999`, so normal invocations retain the full approved namespace.
- **Rationale**: Candidate codes satisfy the existing 6-10 ASCII alphanumeric rule; the planned fictional name must satisfy existing municipality name rules. A matching code and name alone could belong to an unrelated row, and a matching UUID alone does not establish the intended candidate tuple. Exact tuple matching makes reruns safe without a schema marker. Explicit exhaustion handling prevents a partial candidate set from being reported as success. A small ordinal override exercises the terminal branch without generating 100,000,000 rows, while preserving the full default namespace and avoiding a schema or production-side test fixture. Keeping the file outside Flyway and application resources prevents automatic execution.
- **Alternatives considered**: Count by code only or code/name (could misclassify unrelated rows); ignore UUID collisions (may result in repeated failed inserts); silently stop at namespace end (false success); Flyway repeatable migration (violates explicit-only execution); destructive reset (destroys unrelated data); startup execution (not explicit); adding a seed-marker column (unapproved schema change).

### Retain historical artifacts and create a cumulative contract

- **Decision**: Do not modify any feature 001 or 002 artifact. Add the feature 003 OpenAPI document as a cumulative copy of feature 002 plus GET listing and page/400 schemas, incrementing its API version to 1.2.0.
- **Rationale**: Each prior feature remains historically stable, while tests and users have one complete current contract.
- **Alternatives considered**: Edit feature 002's OpenAPI (changes approved history); maintain only a listing fragment (loses cumulative route security); keep feature 003 scope test implementation-only (weakens contract enforcement).

## Direct and Indirect Impact Summary

| Surface | Direct impact | Indirect regression evidence |
|---|---|---|
| Request parsing | New raw multi-value validation, duplicate-field sort parser, and checked offset bound | Reject blank, duplicate scalar/field, integer-overflow, unsupported, extra-delimiter, and oversized offset cases before repository calls |
| Repository | `JpaSpecificationExecutor` and one Municipality specification | Existing exact `findByCode` and write paths remain unchanged |
| Query semantics | `Page`, sorted `Pageable`, and filtering-only Specification | Filtered count, out-of-range content, `%`/`_` escaping, AND semantics, collation order, deterministic ties, JPA integer offset boundary |
| API contract | GET collection and page schema | POST, UUID GET, and by-code GET remain byte-for-byte represented and tested |
| Security/errors | Exact collection grant and listing `INVALID_REQUEST` | 401/403 priority and existing UUID/code errors are preserved |
| Seed tooling | One explicit SQL file | Exact UUID/code/name recognition, same-count/smaller-count reruns, collision skips, explicit namespace-exhaustion failure, and no startup/Flyway execution |

## Technical Unknowns

No feature-level or implementation-choice `NEEDS CLARIFICATION` items remain. The only implementation-time checks are to prove the exact Spring Data/Hibernate behavior against PostgreSQL through the planned integration tests; the installed versions and required APIs are established.
