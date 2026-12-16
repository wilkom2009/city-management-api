# Quickstart: Municipality Registration and Retrieval

This guide describes reproducible Phase A validation after implementation. Phase B deployment, CI/CD, cloud infrastructure, production key management, and real identity-provider integration are deferred.

For concrete local PostgreSQL startup, application environment configuration, and OpenSSL/Python commands that generate an ephemeral RSA key pair and ADMIN/READER tokens, see the repository [README](../../README.md). This guide supplements those setup steps with the API verification scenarios below.

## Prerequisites

- Java 21.
- Docker available to Testcontainers.
- Maven Wrapper from the repository root.
- OpenSSL, Python 3, and `curl` for the local manual smoke test described in the README.
- PostgreSQL is the target runtime and integration-test database; H2 and H2 Console are not used.
- For manual HTTP checks: a reachable PostgreSQL instance, a locally generated RSA key pair, and a local JWT-signing utility. The private key remains on the developer's machine and must never be committed.
- Phase A does not require OIDC discovery or a running identity provider. The API does not provide a token-generation endpoint.

## Automated validation

From the repository root, run:

```bash
./mvnw clean test
```

Expected outcomes:

- Unit tests cover trimming, uppercase normalization, ASCII-only code validation, name validation, and role mapping to `ROLE_ADMIN` and `ROLE_READER`.
- Security tests use locally generated RSA test keys and verify RS256 signature acceptance/rejection, issuer and audience validation, expiration validation with 60 seconds of clock skew, stateless behavior, and deny-by-default authorization. Tests must demonstrate failure before implementing the behavior.
- API/security tests verify `201`, `400`, `401`, `403`, `404`, `409`, and sanitized `500` outcomes. All error outcomes use RFC 9457 `application/problem+json` and the stable `errorCode` values in the OpenAPI contract.
- PostgreSQL Testcontainers integration tests apply Flyway migrations, persist and retrieve a municipality, and submit concurrent equivalent codes. Exactly one concurrent request succeeds; each losing request reports a duplicate.
- The Maven test command exits successfully.

## Manual API smoke test (local Phase A)

Generate a local RSA key pair and keep its private key outside committed source. Configure the application through Spring's external configuration mechanism with:

- `security.jwt.public-key`: the matching RSA public key in the configured PEM representation.
- `security.jwt.issuer`: the expected local token issuer.
- `security.jwt.audience`: the expected API audience.
- PostgreSQL connection properties for the local database.

Use a local signing utility (not an API endpoint) to create short-lived RS256 tokens whose `iss` and `aud` match the configured values, whose `exp` is valid, and whose `roles` claim is an array containing `ADMIN` or `READER`. Keep the private key and tokens local; do not commit them. Each request must carry a valid signed bearer token. No OIDC discovery or identity-provider process is needed.

Using a locally signed ADMIN bearer token, submit a request to `POST /api/v1/municipalities`:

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

Use the returned UUID with `GET /api/v1/municipalities/{id}` and either an ADMIN or READER token. Expected: `200 OK` with the same `id`, `code`, and `name`. A non-existent UUID returns `404` with `errorCode: MUNICIPALITY_NOT_FOUND`; an invalid UUID path value returns `400` with `errorCode: INVALID_MUNICIPALITY_ID`. A READER registration attempt returns `403` with `errorCode: FORBIDDEN`. A missing or invalid token returns `401` with `errorCode: UNAUTHENTICATED`. Confirm that tokens with an invalid signature, issuer, or audience, or expired beyond the 60-second allowance, are rejected; a token expired within the configured skew may be accepted.

Submit an equivalent code again, including a different case or surrounding whitespace. Expected: `409 Conflict`, `application/problem+json`, `errorCode: MUNICIPALITY_CODE_CONFLICT`, and no second record. Submit invalid input to verify `400` with `errorCode: REQUEST_VALIDATION_FAILED`, field-level error names, and no echoed submitted values. Malformed request representations use `INVALID_REQUEST`.

Trigger an unexpected server failure in a controlled test environment. Expected: `500 Internal Server Error`, `application/problem+json`, and `errorCode: INTERNAL_ERROR`; the body contains only generic, sanitized details and no exception text, stack trace, SQL, token, or submitted value.

## Deferred scope

- Phase B: deployment, CI/CD, cloud infrastructure, production key lifecycle, and real identity-provider integration (including OIDC discovery).
- Select the local signing utility used by each developer if the team wants to standardize one; this does not block Phase A implementation or verification.

## Contract and model

See [the OpenAPI contract](./contracts/openapi.yaml) and [the data model](./data-model.md) for request/response fields, role requirements, normalization, and validation rules.
