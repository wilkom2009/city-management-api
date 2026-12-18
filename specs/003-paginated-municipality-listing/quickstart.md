# Quickstart: Paginated Municipality Listing

This guide validates the approved feature 003 plan. This planning workflow does not
implement or execute the feature; implementation requires a passing revised analysis
gate and a separate human request.

## Prerequisites

- Java 21.
- Docker available for Testcontainers PostgreSQL.
- Repository Maven Wrapper.
- Existing PostgreSQL and RS256 JWT verification configuration.
- ADMIN and READER JWTs generated with the existing local test approach; keep signing material and tokens outside committed source.
- `psql` and a non-production PostgreSQL database only for the optional development seed check.

## Automated TDD validation

Before implementation, add focused tests and demonstrate that they fail for the missing listing behavior. Then implement only enough to make each focused group pass:

1. Query parsing tests for defaults, duplicate scalar parameters, duplicate sort fields, blanks, integer range, the cross-parameter offset bound, malformed criteria, exact fields, and case-insensitive directions.
2. Service tests for mapping the validated query to repository/specification execution and for returning a read-only mapped `Page`.
3. PostgreSQL integration tests using only domain-valid municipality records (for example `ALPHA1` / `River Town` and `ALPHA2` / `Riverside`) for AND filters, literal `%`, `_`, and `\` filter values, case-insensitive matching, multiple sort priority, case-insensitive name order, code tie-breaking, filtered totals, and out-of-range pages.
4. MockMvc tests for ADMIN/READER responses and HTTP 400 Problem Details.
5. Security tests for 401/403 precedence, no disclosure, and no service/repository interaction on denied requests.
6. Contract/route and regression tests for all feature 001 and 002 operations.
7. Seed script integration verification for collisions, same-N reruns, smaller-N reruns, preservation, and explicit-only execution.

Run the complete required verification from the repository root:

```bash
./mvnw clean test
```

The command must exit successfully. Record any skipped Testcontainers or environment limitation rather than treating it as a pass.

## Core endpoint scenarios

With an authorized ADMIN or READER token:

```bash
curl \
  -H "Authorization: Bearer <TOKEN>" \
  "http://localhost:8080/api/v1/municipalities"
```

Expected: HTTP 200, page 0, size 20, and code-ascending order.

```bash
curl \
  -H "Authorization: Bearer <TOKEN>" \
  "http://localhost:8080/api/v1/municipalities?page=2&size=20&sort=name,DESC&sort=code,ASC&codePrefix=ab&nameContains=river"
```

Expected: case-insensitive name descending, code ascending for equal names, both literal filters combined with AND, and metadata for the filtered set before selecting page 2.

```bash
curl \
  -H "Authorization: Bearer <TOKEN>" \
  "http://localhost:8080/api/v1/municipalities?page=21474836&size=100"
```

The offset rule is `page * size <= 2147483647`, checked before repository access without overflowing arithmetic. For `size=100`, `page=21474836` has a supported offset (2,147,483,600); expected for a normal dataset: HTTP 200, empty `content`, requested page and size, and accurate totals. `page=21474837&size=100` exceeds the supported offset and returns HTTP 400 `INVALID_REQUEST`. With `size=1`, `page=2147483647` is the maximum valid page.

The following must all return HTTP 400 with `errorCode: INVALID_REQUEST` and no raw supplied value in the detail:

```text
?page=-1
?page=
?page=one
?page=1&page=2
?page=2147483648
?page=21474837&size=100
?page=2147483647&size=100
?size=0
?size=101
?size=20&size=21
?codePrefix=ALPHA&codePrefix=ALPHA
?nameContains=River&nameContains=river
?sort=population,asc
?sort=code,sideways
?sort=code
?sort=
?sort=,asc
?sort=code,asc,extra
?sort=code,asc&sort=code,desc
```

Repeated `sort` fields are valid when unique:

```text
?sort=name,desc&sort=code,asc
```

## Literal filter scenarios

Use only domain-valid municipality fixtures, such as code `ALPHA1`, name `River Town`; code `ALPHA2`, name `Riverside`; and case variants with allowed letters, spaces, and hyphens. Do not put `%` or `_` in municipality codes or names because the existing municipality validation rules forbid them. Exercise `%` and `_` in filter values:

```text
?codePrefix=ALPHA%25
?nameContains=River%25
?nameContains=River%5F
```

Expected: all three filters return no fixtures; `%` and `_` are literal characters and never broaden results as SQL wildcards would. By contrast, `codePrefix=ALPHA` and `nameContains=River` match the domain-valid records. Empty and whitespace-only filters behave as omitted, while a non-blank value with surrounding spaces retains those spaces as literal matching characters.

## Security scenarios

- Missing bearer token: 401 `UNAUTHENTICATED`.
- Malformed bearer token: 401 `UNAUTHENTICATED`.
- Valid token without ADMIN/READER: 403 `FORBIDDEN`.
- Denied requests with malformed listing parameters: security outcome remains authoritative, and no municipality field or service call is observable.
- ADMIN and READER can list; registration remains ADMIN-only.

## Read-only and regression scenarios

Before and after listing success and failure:

- Municipality count and every existing row are unchanged.
- Registration, UUID retrieval, and code retrieval retain all approved outcomes.
- `/api/v1/municipalities/by-code` retains invalid-UUID behavior.
- Excluded update/delete/user routes remain denied.
- The feature 001 and 002 contract files remain unchanged.

The cumulative [OpenAPI contract](./contracts/openapi.yaml) must expose exactly the four approved operations represented by POST and GET collection, UUID GET, and code GET, without adding update/delete/user operations.

## Development seed validation

After implementation, on a non-production database:

```bash
psql \
  -h "${PGHOST:-localhost}" \
  -p "${PGPORT:-5432}" \
  -U "${PGUSER:?Set PGUSER}" \
  -d "${PGDATABASE:?Set PGDATABASE}" \
  -v ON_ERROR_STOP=1 \
  -v seed_count=45 \
  -f scripts/seed-municipalities.sql
```

`psql` uses PostgreSQL connection options/environment variables, not the application's `jdbc:postgresql:` URL. Configure authentication with the local `.pgpass` file or allow `psql` to prompt; do not put credentials in the command.

Verify:

1. At least 45 eligible deterministic fictional municipalities exist, each identified by its exact deterministic UUID, code, and name tuple.
2. The command can run repeatedly with N=45 without adding duplicate intended rows; a row matching only the candidate code or only its UUID is not counted as a prior seed record.
3. Running with a smaller N leaves all prior and unrelated rows intact.
4. A pre-existing colliding candidate code or UUID with a different UUID/code/name tuple is skipped, not overwritten; later candidates fill the count.
5. N=0 performs no writes.
6. Application startup and Flyway apply no seed records because the script is outside `src/main/resources/db/migration`.
7. If all deterministic candidates in the finite namespace are exhausted before N exact tuples exist, the script returns an explicit failure/nonzero status and never reports success. Exercise the terminal-ordinal error branch in an isolated test by passing `-v seed_namespace_last_ordinal=0` (or another small validated ordinal) after creating a collision or requesting an unattainable count; without this test-only override, every normal invocation retains the complete `CM00000000` through `CM99999999` namespace.

See the [data model](./data-model.md) for query/page invariants and the [research decisions](./research.md) for implementation-selection rationale.
