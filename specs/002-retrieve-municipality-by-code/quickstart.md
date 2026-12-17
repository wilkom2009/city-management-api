# Quickstart: Retrieve Municipality by Business Code

This is a validation guide for the proposed feature 002 plan. No implementation is performed by this planning workflow.

## Prerequisites

- Java 21.
- Docker available to Testcontainers.
- Repository Maven Wrapper.
- Existing feature 001 application configuration for PostgreSQL and RS256 JWT verification.
- ADMIN and READER JWTs generated with the existing local security-test approach; keep signing material and tokens outside committed source.

## Automated validation

From the repository root, run:

```bash
./mvnw clean test
```

The completed implementation must prove all of the following:

### Code lookup behavior

- ADMIN and READER both receive `200 OK` for an existing code.
- The response contains the same UUID, normalized code, and name as UUID retrieval.
- Lowercase input and accepted surrounding whitespace resolve to the same canonical code.
- The repository receives the normalized uppercase value.
- A valid but unknown code returns `404` with `MUNICIPALITY_NOT_FOUND`.

### Invalid-code behavior

For the complete `/by-code/{code}` route, codes of length 5 or 11, whitespace-only decoded values, punctuation, internal whitespace, and non-ASCII letters return `400` with `INVALID_MUNICIPALITY_CODE`.

The incomplete request:

```http
GET /api/v1/municipalities/by-code
```

still returns `400` with `INVALID_MUNICIPALITY_ID`, proving it was handled by the preserved UUID route.

### Security behavior

- A request without a valid bearer token returns `401` with `UNAUTHENTICATED`.
- An authenticated principal without ADMIN or READER returns `403` with `FORBIDDEN`.
- Neither denied case discloses municipality fields for known or unknown codes.
- Registration remains ADMIN-only.
- UUID retrieval remains available to ADMIN and READER.
- Excluded operations remain denied.

### Persistence and invariants

- PostgreSQL integration confirms an existing Municipality can be found by normalized code.
- Every success and failure remains read-only.
- The existing registration uniqueness behavior still rejects equivalent duplicate codes.
- No Flyway migration beyond feature 001 is applied.

### Regression and contract checks

- Existing feature 001 tests pass without weakening their assertions.
- The feature 002 cumulative [OpenAPI contract](./contracts/openapi.yaml) exposes exactly registration, UUID retrieval, and code retrieval.
- The feature 001 contract remains unchanged and its two operations remain a subset of the cumulative API.
- Unexpected failures continue to use sanitized `INTERNAL_ERROR` responses.
- `./mvnw clean test` exits successfully.

## Manual API checks

After registering a Municipality through the existing feature 001 flow, use the returned code:

```bash
curl \
  -H "Authorization: Bearer <ADMIN_OR_READER_TOKEN>" \
  "http://localhost:8080/api/v1/municipalities/by-code/ab1234"
```

Expected: `200 OK` with the same `id`, `code`, and `name` returned by UUID retrieval.

To exercise accepted surrounding whitespace, URL-encode the spaces:

```bash
curl \
  -H "Authorization: Bearer <ADMIN_OR_READER_TOKEN>" \
  "http://localhost:8080/api/v1/municipalities/by-code/%20ab1234%20"
```

Expected: the same `200 OK` response.

Use an invalid value such as `AB12` or a valid unregistered value such as `ZZ9999`:

- `AB12` must return `400`, `application/problem+json`, and `errorCode: INVALID_MUNICIPALITY_CODE`.
- `ZZ9999` must return `404`, `application/problem+json`, and `errorCode: MUNICIPALITY_NOT_FOUND`.

Finally, call `/api/v1/municipalities/by-code` without a final code segment. Expected: `400` with `errorCode: INVALID_MUNICIPALITY_ID`.

See [the cumulative OpenAPI contract](./contracts/openapi.yaml) and [the data model](./data-model.md) for the resulting public surface and invariants.
