# Phase 1 Quickstart: Delete Municipality

This guide becomes runnable after implementation of the approved plan.
The planning workflow does not run or create implementation tests.

## Prerequisites

- Java 21.
- Maven Wrapper in the repository.
- A Docker-compatible runtime for Testcontainers PostgreSQL.
- Approved DEL-014 and DEL-016, plus the overall technical plan and Flyway V3
  append-only audit enforcement.
- JWT public key, configured issuer, and audience for application/API tests.

## Configuration

For deterministic tests, configure at least one municipality for each
simulator outcome:

```yaml
municipality:
  deletion:
    dependency-simulator:
      enabled: true
      default-outcome: UNREFERENCED
      outcomes:
        AB1234: UNREFERENCED
        CD5678: REFERENCED
        EF9012: UNAVAILABLE
```

The simulator is local/test only and must be explicitly enabled. With simulation
enabled, the approved default is `UNREFERENCED`; without a verifier or on a
verification failure, the API fails closed with 503. Do not place business
codes in production logic.

## Focused Red-Green-Refactor commands

Expected test class names are supplied so the implementation tasks can use
stable focused selectors:

```bash
./mvnw -Dtest=MunicipalityDeletionServiceTest test
./mvnw -Dtest=MunicipalityDeletionApiTest test
./mvnw -Dtest=MunicipalityDeletionSecurityTest test
./mvnw -Dtest=MunicipalityDeletionIntegrationTest,MunicipalityDeletionConcurrencyIntegrationTest test
./mvnw -Dtest=MunicipalityRetrievalApiTest,MunicipalityScopeTest test
```

For each new behavior, first run its focused test and confirm failure for the
missing capability rather than an unrelated setup error. Implement the smallest
production change, rerun the selector, then run the adjacent regression set.

## Validation scenarios

### 1. Retrieve a strong ETag

```bash
curl -i \
  -H "Authorization: Bearer ${ADMIN_TOKEN}" \
  "http://localhost:8080/api/v1/municipalities/by-code/AB1234"
```

Expected:

- HTTP 200.
- JSON body remains `{ "id", "code", "name" }`.
- A quoted strong `ETag` header is present.
- Retrieval by UUID for the same row returns the identical body and ETag.

```bash
curl -i \
  -H "Authorization: Bearer ${ADMIN_TOKEN}" \
  "http://localhost:8080/api/v1/municipalities/${MUNICIPALITY_ID}"
```

### 2. Delete an eligible municipality

```bash
curl -i -X DELETE \
  -H "Authorization: Bearer ${ADMIN_TOKEN}" \
  -H "Deletion-Reason: REGISTERED_BY_MISTAKE" \
  -H 'If-Match: "<current-strong-etag>"' \
  "http://localhost:8080/api/v1/municipalities/by-code/AB1234"
```

Expected:

- HTTP 204 with no response body.
- GET by UUID and code now returns 404.
- Listing omits the municipality.
- Exactly one audit row exists with the pre-delete UUID/code/name, validated
  issuer/subject, reason, and UTC timestamp.
- The normalized code can later be registered as a new row.

### 3. Unsafe deletion cases

Use the configured test codes:

| Request change | Expected |
|---|---|
| Code `CD5678` with otherwise valid headers | 409 `MUNICIPALITY_IN_USE`; municipality unchanged |
| Code `EF9012` | 503 `DEPENDENCY_CHECK_UNAVAILABLE`; municipality unchanged |
| Simulator absent or verifier throws | 503 `DEPENDENCY_CHECK_UNAVAILABLE`; municipality unchanged |
| Missing `If-Match` | 428 `PRECONDITION_REQUIRED` |
| Blank, malformed, wildcard, or multiple-ETag `If-Match` | 400 `INVALID_IF_MATCH` |
| Weak or old `If-Match` | 412 `MUNICIPALITY_VERSION_MISMATCH` |
| Missing/blank/unsupported `Deletion-Reason` | 400 `INVALID_DELETION_REASON` |
| Invalid code | 400 `INVALID_MUNICIPALITY_CODE` |
| Valid unknown code | 404 `MUNICIPALITY_NOT_FOUND` |
| Token without valid issuer/subject | 401 `UNAUTHENTICATED` |
| Authenticated READER | 403 `FORBIDDEN` |

When several failures apply, verify only the first response defined in DEL-013.

### 4. Atomic audit failure

Inject an audit repository/constraint failure in the integration test, then make
an otherwise valid deletion request.

Expected:

- HTTP 500 `INTERNAL_ERROR`.
- Municipality remains retrievable and listed.
- No audit row is committed.
- Response contains no sensitive internal detail.

Also verify application startup fails when the mandatory synchronous audit
listener is not registered, and that no asynchronous or separate transaction
can commit partial audit work.

### 5. Concurrent deletion and code reuse

1. Retrieve one ETag.
2. Start two DELETE requests concurrently with that validator.
3. Expect at most one 204 and exactly one audit row.
4. Register a new municipality with the released code.
5. Retry deletion with the old validator.
6. Expect 412 and prove the replacement row remains.

Verify an optimistic-lock race after the transaction begins. After rollback,
the request must perform a separate existence check and return 404 if another
delete committed, otherwise 412. It must not retry deletion.

### 6. Regression and cumulative contract

Verify:

- Individual GET bodies are byte-for-byte compatible aside from headers.
- POST and paginated listing expose no individual ETag.
- Existing registration, UUID/code retrieval, listing, security, and Problem
  Details behavior remains passing.
- No DELETE route accepts a municipality UUID as its `{code}` path value.
- The cumulative [OpenAPI contract](./contracts/openapi.yaml) matches route and
  error-code scope.

## Full verification

```bash
./mvnw clean test
```

Completion requires the actual command output from this run. A failed command,
missing Docker-compatible runtime, or skipped integration test must be reported
as a verification gap rather than a successful outcome.
