# Quickstart: Municipality Registration and Retrieval

This guide describes the reproducible validation expected after implementation. It does not configure or select an identity provider.

## Prerequisites

- Java 21.
- Docker available to Testcontainers.
- Maven Wrapper from the repository root.
- PostgreSQL is the target runtime and integration-test database; H2 and H2 Console are not used.
- For manual HTTP checks: a reachable PostgreSQL instance and approved JWT issuer/verification configuration. Provider-specific values are pending approval; do not use placeholder values as real credentials.

## Automated validation

From the repository root, run:

```bash
./mvnw clean test
```

Expected outcomes:

- Unit tests cover trimming, uppercase normalization, ASCII-only code validation, name validation, and role mapping.
- API/security tests verify stateless token handling, no server-side session, deny-by-default behavior, and `201`, `400`, `401`, `403`, `404`, `409`, and sanitized `500` outcomes. All error outcomes use RFC 9457 `application/problem+json` and the stable `errorCode` values in the OpenAPI contract.
- PostgreSQL Testcontainers integration tests apply Flyway migrations, persist and retrieve a municipality, and submit concurrent equivalent codes. Exactly one concurrent request succeeds; each losing request reports a duplicate.
- The Maven test command exits successfully.

## Manual API smoke test (after provider and database configuration are approved)

Set deployment-appropriate PostgreSQL connection properties and the selected issuer/JWKS configuration through the application's supported external configuration mechanism. Do not commit credentials or tokens. Each HTTP request must carry a valid signed JWT; the API is stateless and does not create an HTTP session. Identity-provider and token-verification settings remain pending approval.

Using a valid ADMIN bearer token, submit a request to `POST /api/v1/municipalities`:

```http
POST /api/v1/municipalities
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json

{
  "code": "  ab1234 ",
  "name": "  Sainte-Marie  "
}
```

Expected: `201 Created`, a `Location` header containing the generated UUID, and a response body with the trimmed uppercase code `AB1234` and case-preserved trimmed name `Sainte-Marie`.

Use the returned UUID with `GET /api/v1/municipalities/{id}` and either an ADMIN or READER token. Expected: `200 OK` with the same `id`, `code`, and `name`. A non-existent UUID returns `404` with `errorCode: MUNICIPALITY_NOT_FOUND`; an invalid UUID path value returns `400` with `errorCode: INVALID_MUNICIPALITY_ID`. A READER registration attempt returns `403` with `errorCode: FORBIDDEN`. A missing or invalid token returns `401` with `errorCode: UNAUTHENTICATED`.

Submit an equivalent code again, including a different case or surrounding whitespace. Expected: `409 Conflict`, `application/problem+json`, `errorCode: MUNICIPALITY_CODE_CONFLICT`, and no second record. Submit invalid input to verify `400` with `errorCode: REQUEST_VALIDATION_FAILED`, field-level error names, and no echoed submitted values. Malformed request representations use `INVALID_REQUEST`.

Trigger an unexpected server failure in a controlled test environment. Expected: `500 Internal Server Error`, `application/problem+json`, and `errorCode: INTERNAL_ERROR`; the body contains only generic, sanitized details and no exception text, stack trace, SQL, token, or submitted value.

## Pending decisions

- Select and approve the identity provider and issuer/JWKS, audience, algorithm, key-rotation, token-lifetime, and clock-skew configuration before manual authenticated checks.
- Confirm treatment of decomposed combining marks, curly apostrophes, and non-ASCII dash variants. The current planning assumption is recorded in the [plan](./plan.md) and [data model](./data-model.md).

## Contract and model

See [the OpenAPI contract](./contracts/openapi.yaml) and [the data model](./data-model.md) for request/response fields, role requirements, normalization, and validation rules.
