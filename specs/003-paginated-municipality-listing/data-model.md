# Data Model: Paginated Municipality Listing

## Persisted Municipality

The existing persisted model is unchanged.

| Field | Type / storage | Relevant listing rules |
|---|---|---|
| `id` | UUID / PostgreSQL `uuid` | Immutable identifier; copied unchanged into each page item. Never a default sort key. |
| `code` | String / `varchar(10)` | Existing normalized, unique, uppercase 6-10 ASCII alphanumeric value. Direct ascending/descending sort; case-insensitive prefix filter; ascending deterministic tie-breaker. |
| `name` | String / `varchar(150)` | Existing validated display name. Case-insensitive substring filter and case-insensitive locale/collation-aware sort. Returned unchanged. |

### Persistence invariants

- No entity, relationship, column, constraint, index, or Flyway migration changes.
- The unique code constraint remains authoritative.
- Listing and invalid listing requests perform no writes.
- The response mapper must produce the same `id`, `code`, and `name` values as registration and both retrieval operations.

## Transient Listing Query

| Field | Type | Default | Rules |
|---|---:|---|---|
| `page` | Integer | 0 | One or zero scalar occurrences; signed base-10 integer; `0..2,147,483,647`, subject to `page × size <= 2,147,483,647`. |
| `size` | Integer | 20 | One or zero scalar occurrences; signed base-10 integer; `1..100`. |
| `sortCriteria` | Immutable ordered list | `code ASC` | Zero or more repeated `sort` values; each is exactly `field,direction`. |
| `codePrefix` | Optional literal String | None | Omitted/empty/blank means no filter; other text is unchanged and case-insensitive. |
| `nameContains` | Optional literal String | None | Omitted/empty/blank means no filter; other text is unchanged and case-insensitive. |

Repeated `page`, `size`, `codePrefix`, or `nameContains` values are invalid, even if duplicate values are identical. Repeated `sort` values are valid because they represent ordered criteria, but each field (`code`, `name`) may occur at most once. An omitted sort uses only `code ASC`; an explicitly present blank `sort` value is invalid.

The offset bound is validated without overflowing arithmetic (for positive size, `page <= 2,147,483,647 / size`). A valid page index with an unsupported offset is invalid and returns sanitized HTTP 400 `INVALID_REQUEST` before repository execution.

### Sort criterion

| Field | Values | Rules |
|---|---|---|
| `field` | `code`, `name` | Exact case-sensitive public tokens. |
| `direction` | `asc`, `desc` | Case-insensitive; canonicalize internally. |

The list order is the priority order. A sort criterion with no comma, more than one comma, a blank component, whitespace around a component, an unsupported field, a duplicate field, or an unsupported direction is invalid. Default `code ASC` is the complete order only when no sort criteria are supplied; an explicitly blank criterion is malformed.

If `code` does not occur in the requested criteria, append `code ASC` as the final deterministic criterion. If code is explicitly present, retain its requested direction and do not append another code order. Because normalized code is unique, ties are fully determined.

## Filter Semantics

Both active filters are combined with AND:

```text
lower(code) LIKE escaped(codePrefix) || '%'
AND lower(name) LIKE '%' || escaped(nameContains) || '%'
```

The actual implementation uses Criteria/JPA expressions and bound literals; the formula is conceptual. The escape character protects `\`, `%`, and `_` in client values. The lower and comparison expressions execute in the active database collation.

## Page Result

| Field | Type | Semantics |
|---|---:|---|
| `content` | Ordered list of Municipality response items | Maximum `size` items from the filtered, sorted result at the requested offset. |
| `page` | Integer | Requested zero-based page, including an out-of-range page. |
| `size` | Integer | Requested size, including a result with no content. |
| `totalElements` | Integer-compatible count | Number of municipalities after both filters and before pagination. |
| `totalPages` | Integer | Zero for an empty filtered set; otherwise ceiling division of total elements by size. |

A valid page at or beyond `totalPages` has HTTP 200 and empty `content`. The page is computed and counted by Spring Data JPA rather than by application-side slicing.

## Fictional Seed Candidate

The development-only seed set is not a new domain entity and adds no schema marker.

- Candidate identity is deterministic from an ascending ordinal in the finite code namespace `CM00000000` through `CM99999999` (100,000,000 candidates).
- The candidate code is `CM` plus an eight-digit decimal ordinal; it satisfies the existing normalized code constraints.
- The candidate name is a domain-valid fictional name (for example, `Fictional Municipality`).
- Its deterministic UUID is `md5('city-management-api:municipality-seed:' || code)::uuid`, so the same candidate code always re-derives the same UUID.
- A prior seed record is recognized only when deterministic UUID, code, and name all match exactly.
- A candidate is "eligible" for the requested N only when its deterministic UUID, code, and name are all present as the exact tuple.
- Existing rows with another value at the candidate code are collisions, are retained unchanged, and cause the script to continue to later candidates.
- A deterministic UUID collision with a different code or name is also skipped.
- If the finite namespace is exhausted before at least N exact tuples exist, the script signals an explicit error/nonzero result and never reports success.
- A request for more than 100,000,000 eligible candidates cannot succeed and must end with the same explicit exhaustion failure.
- Normal invocations always use the complete namespace ending at ordinal `99999999`.
  Isolated integration tests may pass `seed_namespace_last_ordinal` in the inclusive
  range `0..99999999` to reach the exhaustion branch without generating exhaustive
  fixture data. The override changes only the namespace upper bound for that explicit
  invocation; omitted values retain the full approved namespace.
- `N = 0` performs no writes.
- A smaller N on a later run never removes rows retained from a previous run.

## State and Lifecycle

- The Municipality aggregate has no listing-related lifecycle.
- Query parsing and repository reads do not mutate Municipality state.
- The seed script is the only feature 003 write path and is outside application startup and Flyway.

## Authorized User

The existing JWT principal with exact `ADMIN` or `READER` authority may list and retrieve Municipality data. Authentication, authority conversion, session policy, 401 handling, and 403 handling are unchanged.

## Stable HTTP Outcomes

| HTTP status | `errorCode` | Listing condition |
|---:|---|---|
| 200 | N/A | Valid request, including empty filtered content and valid out-of-range page. |
| 400 | `INVALID_REQUEST` | Missing scalar value, duplicate scalar, malformed integer, integer/range violation, malformed/unsupported sort, or another invalid listing query. |
| 401 | `UNAUTHENTICATED` | Missing or invalid bearer token. |
| 403 | `FORBIDDEN` | Authenticated principal lacks both ADMIN and READER. |
| 500 | `INTERNAL_ERROR` | Unexpected server failure, with sanitized existing behavior. |

Existing registration, UUID retrieval, and code retrieval outcomes remain unchanged and are defined in the cumulative contract.
