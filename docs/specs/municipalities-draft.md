# Gestion des municipalités

**Status:** Approved

## Source and authority

This document is the authoritative functional specification for municipality creation and retrieval.

It must be read with:

- [Business rules](../BUSINESS-RULES.md);
- [Architecture](../ARCHITECTURE.md);
- [Engineering standards](../ENGINEERING-STANDARDS.md);
- [ADR 001: Application Architecture](../adr/001-application-architecture.md);
- [ADR 002: Database Strategy](../adr/002-database-strategy.md);
- [ADR 003: Cloud Deployment Strategy](../adr/003-cloud-deployment-strategy.md).

The accepted decisions in those documents remain authoritative. This specification does not replace or modify them.
Project-wide API error and security requirements are established by [Engineering Standards](../ENGINEERING-STANDARDS.md).

## Scope

### In scope

- Create a municipality.
- Retrieve a municipality by UUID.
- Retrieve a municipality by its unique code.
- Validate municipality codes and names.
- Apply municipality permissions to create and retrieve operations.

### Out of scope

- Update municipalities.
- Delete municipalities.
- List municipalities.
- Pagination, filtering or sorting.
- Internal user management.
- Amazon Cognito.
- Identity provider selection.
- Relationships with districts or streets.
- Audit fields, lifecycle status and soft deletion.

## Stable requirements

### Municipalities

- **REQ-MUN-001:** The system MUST allow an authenticated administrator to create a municipality.
- **REQ-MUN-002:** Creation MUST require a mandatory, user-provided municipality code.
- **REQ-MUN-003:** Municipality codes MUST contain between 6 and 10 ASCII alphanumeric characters, inclusive.
- **REQ-MUN-004:** Surrounding whitespace in municipality codes MUST be trimmed before validation and storage.
- **REQ-MUN-005:** Municipality codes MUST be normalized to uppercase before storage and uniqueness checks.
- **REQ-MUN-006:** Municipality codes MUST forbid internal whitespace and special characters.
- **REQ-MUN-007:** Municipality code uniqueness MUST be case-insensitive and enforced by the database, including concurrent creation attempts.
- **REQ-MUN-008:** Creation MUST require a mandatory municipality name.
- **REQ-MUN-009:** Municipality names MUST contain 2 to 150 characters after surrounding whitespace is trimmed.
- **REQ-MUN-010:** Municipality names MUST allow letters, including accented letters, spaces, apostrophes and hyphens.
- **REQ-MUN-011:** Municipality names MUST reject digits and any characters outside the approved character set.
- **REQ-MUN-012:** Surrounding whitespace in municipality names MUST be trimmed before storage.
- **REQ-MUN-013:** Municipality name letter case MUST be preserved.
- **REQ-MUN-014:** Duplicate municipality names MUST be allowed.
- **REQ-MUN-015:** The system MUST generate an immutable UUID for each municipality.
- **REQ-MUN-016:** The system MUST allow an administrator or reader to retrieve a municipality by its UUID.

### API contract

- **REQ-MUN-017:** The system MUST expose creation at `POST /api/v1/municipalities`.
- **REQ-MUN-018:** A creation request MUST contain `code` and `name`.
- **REQ-MUN-019:** A successful creation MUST return `201 Created`, the response fields `id`, `code` and `name`, and a `Location` header for the created municipality.
- **REQ-MUN-020:** The system MUST expose retrieval at `GET /api/v1/municipalities/{id}`.
- **REQ-MUN-021:** A successful retrieval MUST return `200 OK` and `id`, `code` and `name`.
- **REQ-MUN-040:** The system MUST allow an administrator or reader to retrieve a municipality by its unique code.
- **REQ-MUN-041:** The system MUST expose code-based retrieval at `GET /api/v1/municipalities/by-code/{code}`.
- **REQ-MUN-042:** Code-based retrieval MUST apply the existing municipality code validation and normalization rules before lookup: trim surrounding whitespace, require 6 to 10 ASCII alphanumeric characters, and normalize to uppercase.
- **REQ-MUN-043:** A successful code-based retrieval MUST return `200 OK` and `id`, `code` and `name`.

### Errors

- **REQ-MUN-022:** Invalid input or malformed UUIDs MUST return `400 Bad Request`.
- **REQ-MUN-023:** An unknown municipality UUID MUST return `404 Not Found`.
- **REQ-MUN-024:** A duplicate municipality code MUST return `409 Conflict`.
- **REQ-MUN-025:** An unexpected internal error MUST return `500 Internal Server Error`.
- **REQ-MUN-026:** API errors MUST use the project-wide RFC 9457 format and stable `errorCode` standard.
- **REQ-MUN-027:** API errors MUST be handled through the project-wide centralized REST exception handling.
- **REQ-MUN-028:** Error responses MUST never expose sensitive technical details.
- **REQ-MUN-044:** A municipality code that is successfully routed and decoded as the `{code}` path value, but rejected by existing municipality domain validation, MUST return `400 Bad Request`.
- **REQ-MUN-045:** A valid code that does not identify a municipality MUST return `404 Not Found`.

The approved municipality error-code taxonomy is:

| HTTP status | `errorCode` |
| ----------- | ----------- |
| 400 | `VALIDATION_ERROR` |
| 400 | `INVALID_UUID` |
| 404 | `MUNICIPALITY_NOT_FOUND` |
| 409 | `MUNICIPALITY_CODE_ALREADY_EXISTS` |
| 500 | `INTERNAL_SERVER_ERROR` |
| Other framework-defined HTTP statuses | `HTTP_ERROR` |

Framework-defined HTTP errors retain their standard status and headers and use `HTTP_ERROR` when no municipality-specific error code applies.

Path-routing or path-variable decoding failures are governed by existing framework HTTP handling, including its applicable status, headers, and error-code conventions. They are not domain code-validation failures and this specification does not assign them `VALIDATION_ERROR`.

### Security

- **REQ-MUN-029:** The API security implementation MUST follow the project-wide Spring Security architecture.
- **REQ-MUN-030:** JWT bearer authentication MUST follow the project-wide OAuth 2.0 Resource Server architecture.
- **REQ-MUN-031:** Sessions MUST remain stateless as required by the project-wide security target.
- **REQ-MUN-032:** An authenticated principal with the `ADMIN` authority MUST be able to create and retrieve municipalities by UUID or code.
- **REQ-MUN-033:** An authenticated principal with the `READER` authority MUST be able to retrieve municipalities by UUID or code and MUST NOT be able to create them.
- **REQ-MUN-034:** A missing or invalid token MUST return `401 Unauthorized`.
- **REQ-MUN-035:** A valid token without sufficient permissions MUST return `403 Forbidden`.
- **REQ-MUN-036:** Security errors MUST use RFC 9457 Problem Details.
- **REQ-MUN-037:** Access MUST be denied by default.
- **REQ-MUN-038:** Production traffic MUST use HTTPS.
- **REQ-MUN-039:** Authorization behavior MUST be covered by tests.

The code-retrieval authorization requirements depend on T08 (Configure JWT authentication and role authorization), which remains Pending in the task decomposition.

## Acceptance criteria

### AC-MUN-001 — Valid municipality creation

**Given** an authenticated caller with `ADMIN` authority and a valid unique code and name,
**when** the caller sends `POST /api/v1/municipalities`,
**then** the municipality is created and the response is `201 Created` with `id`, normalized `code`, trimmed `name`, and a `Location` header.

### AC-MUN-002 — Code normalization

**Given** an authenticated caller with `ADMIN` authority,
**when** the caller submits a code with surrounding whitespace and lowercase letters,
**then** the stored and returned code has surrounding whitespace removed and is uppercase.

### AC-MUN-003 — Code validation

**Given** an authenticated caller with `ADMIN` authority,
**when** the caller submits a code whose length is 6, 7, 8, 9 or 10 ASCII alphanumeric characters after surrounding whitespace is trimmed,
**then** that code is accepted when otherwise unique.

**Given** an authenticated caller with `ADMIN` authority,
**when** the caller submits a code that contains fewer than 6 or more than 10 ASCII alphanumeric characters after surrounding whitespace is trimmed,
**or** contains internal whitespace or special characters,
**then** the request is rejected with `400 Bad Request` and an RFC 9457 response.

### AC-MUN-003A — Missing and null municipality fields

**Given** an authenticated caller with `ADMIN` authority,
**when** the caller omits `code` or `name`, or submits `code` or `name` as null,
**then** the request is rejected with `400 Bad Request` and an RFC 9457 response.

### AC-MUN-004 — Case-insensitive duplicate code

**Given** an existing municipality with code `ABC123`,
**when** an `ADMIN` attempts to create another municipality with code `abc123`,
**then** the creation is rejected with `409 Conflict` and an RFC 9457 response.

### AC-MUN-005 — Concurrent duplicate code creation

**Given** multiple valid creation attempts use a previously unused case-insensitive municipality code,
**when** the attempts are processed concurrently,
**then** exactly one attempt succeeds with `201 Created` and every other attempt is rejected as `409 Conflict`.

### AC-MUN-006 — Name validation

**Given** an authenticated caller with `ADMIN` authority,
**when** the submitted name is shorter than 2 characters, longer than 150 characters, empty after trimming, contains digits or contains characters outside the approved character set,
**then** the request is rejected with `400 Bad Request` and an RFC 9457 response.

### AC-MUN-007 — Name preservation

**Given** an authenticated caller with `ADMIN` authority,
**when** the caller submits a valid name containing surrounding whitespace and mixed letter case,
**then** the surrounding whitespace is removed and the letter case is preserved.

### AC-MUN-008 — Duplicate names

**Given** municipalities already exist with the same name,
**when** an `ADMIN` creates a municipality with that name and a unique valid code,
**then** the creation succeeds.

### AC-MUN-009 — Municipality retrieval

**Given** an existing municipality UUID,
**when** an `ADMIN` or `READER` sends `GET /api/v1/municipalities/{id}`,
**then** the response is `200 OK` with `id`, `code` and `name`.

### AC-MUN-010 — Unknown municipality

**Given** a well-formed UUID that does not identify a municipality,
**when** an authorized caller retrieves that UUID,
**then** the response is `404 Not Found` and an RFC 9457 response.

### AC-MUN-011 — Malformed identifier

**Given** an authorized caller submits a malformed UUID,
**when** the caller sends `GET /api/v1/municipalities/{id}`,
**then** the response is `400 Bad Request` and an RFC 9457 response.

### AC-MUN-012 — Reader restriction

**Given** an authenticated caller with `READER` authority,
**when** the caller attempts to create a municipality,
**then** the response is `403 Forbidden` and an RFC 9457 response.

### AC-MUN-013 — Missing or invalid authentication

**Given** a missing or invalid JWT,
**when** the caller invokes create or retrieve,
**then** the response is `401 Unauthorized` and an RFC 9457 response.

### AC-MUN-014 — Unexpected error

**Given** an unexpected internal failure,
**when** a valid create or retrieve request is processed,
**then** the response is `500 Internal Server Error`, an RFC 9457 response, a stable `errorCode`, and no sensitive technical details.

### AC-MUN-015 — Municipality retrieval by code

**Given** an existing municipality with code `ABC123` and an authenticated caller with `ADMIN` or `READER` authority,
**when** the caller sends `GET /api/v1/municipalities/by-code/{code}` with a code that has surrounding whitespace and lowercase letters,
**then** the code is trimmed and normalized to uppercase before lookup and the response is `200 OK` with `id`, `code` and `name`.

### AC-MUN-016 — Invalid code lookup

**Given** an authenticated caller with `ADMIN` or `READER` authority,
**when** the request is successfully routed and the decoded `{code}` value reaches municipality domain validation but is shorter than 6 or longer than 10 ASCII alphanumeric characters, or contains internal whitespace or special characters,
**then** the response is `400 Bad Request` with an RFC 9457 response and `errorCode` `VALIDATION_ERROR`.

Requests rejected during path routing or path-variable decoding follow existing framework HTTP handling and are not covered by this domain-validation criterion.

### AC-MUN-017 — Unknown municipality code

**Given** a valid municipality code that does not identify an existing municipality,
**when** an authenticated caller with `ADMIN` or `READER` authority sends `GET /api/v1/municipalities/by-code/{code}`,
**then** the response is `404 Not Found` with an RFC 9457 response and `errorCode` `MUNICIPALITY_NOT_FOUND`.

### AC-MUN-018 — Code retrieval authorization

**Given** a missing or invalid JWT, or an authenticated caller without sufficient authority,
**when** the caller sends `GET /api/v1/municipalities/by-code/{code}`,
**then** the response is respectively `401 Unauthorized` or `403 Forbidden` with an RFC 9457 response.

## Key entities

- **Municipality:** A municipality identified by a server-generated immutable UUID, with a normalized unique code and a validated name.

## Approved error-code taxonomy

The municipality API MUST use the approved status-to-`errorCode` mappings listed in the Errors section. Invalid municipality input maps to `VALIDATION_ERROR`; for code lookup, this applies to code values that reach domain validation and violate the code rules. Path-routing and path-variable decoding failures follow framework-defined HTTP handling and its applicable error-code convention. Malformed UUID path identifiers map to `INVALID_UUID`. An unknown municipality UUID or valid code maps to `MUNICIPALITY_NOT_FOUND`. The 401/403 authentication and authorization error-code policy remains outside this taxonomy and is addressed with the security task.

The JWT issuer, JWKS endpoint and other identity-provider configuration are deliberately deferred because an identity provider has not been selected.

## Test responsibility

Implementation must include authorization tests for:

- missing and invalid tokens;
- insufficient permissions;
- `ADMIN` create and retrieve;
- `READER` retrieve;
- `READER` denial for create;
- `ADMIN` and `READER` code-based retrieval, including missing/invalid-token and insufficient-authority cases.