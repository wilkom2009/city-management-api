# Research: Municipality Registration and Retrieval

## Decisions

### Persist normalized municipality codes and enforce uniqueness in PostgreSQL

- **Decision**: Trim and validate the incoming code in the application, normalize valid ASCII alphanumeric characters to uppercase, persist only the normalized value, and place a unique constraint on the persisted `code`. Do not use a check-then-insert query as the uniqueness guarantee. Translate a unique-constraint violation into the documented duplicate-code response.
- **Rationale**: Equivalent inputs become the same stored value. The database constraint arbitrates concurrent inserts and keeps the invariant valid regardless of application request timing. A check constraint can also restrict stored codes to uppercase ASCII alphanumerics.
- **Alternatives considered**: Application-only pre-check (racy); explicit locking or serializable transactions (unnecessary when the unique constraint is sufficient); case-insensitive database index (adds collation/index behavior when the feature already requires canonical uppercase storage).

### Use a single Municipality persistence model and a versioned Flyway migration

- **Decision**: Persist UUID, normalized code, and name in one municipality table. Use PostgreSQL UUID and bounded text/varchar columns, a primary key on UUID, a unique constraint and format check on code, and required/length constraints on name. Create the schema with a versioned Flyway SQL migration; do not rely on ORM schema generation in production.
- **Rationale**: The approved scope has one aggregate and no related entities. The migration is reviewable and repeatable across environments, while database constraints defend core invariants. The current project skeleton includes H2 and H2 Console dependencies; the target persistence stack replaces both with PostgreSQL JDBC, Spring Data JPA, and Flyway. H2 is not retained for an alternate runtime profile or as a test substitute.
- **Alternatives considered**: A separate code registry table (not justified); database-generated UUID (application generation better aligns with the opaque ID contract and lets the service return it without depending on database-specific generation); Hibernate `ddl-auto` schema generation (does not provide the required versioned migration history); H2 for runtime or integration testing (does not verify PostgreSQL behavior and is not the approved target database).

### Keep validation at the API boundary and in the domain

- **Decision**: Normalize and validate code/name input before persistence. Use `Locale.ROOT` for uppercase conversion, ASCII-specific code validation, Unicode code-point length for names, and a narrow allowlist for name characters. Persist the normalized code and trimmed name; preserve the name's case.
- **Rationale**: HTTP validation gives clients actionable field errors, while domain validation protects the invariant from non-HTTP callers. Code-point counting avoids Java UTF-16 `String.length()` miscounting supplementary Unicode letters.
- **Alternatives considered**: Rely only on persistence constraints (poor field-level feedback); use Java UTF-16 code-unit count (does not match the assumed character interpretation); normalize name case or impose name uniqueness (contradicts the approved specification).
- **Approved**: Apply no additional Unicode normalization. Accept Unicode letters, U+0020, ASCII apostrophe, and ASCII hyphen-minus. Reject decomposed combining marks, curly apostrophes, and non-ASCII dash variants. Measure the name by Unicode code points after trimming.

### Use locally verified RS256 JWTs with explicit role conversion

- **Decision**: For Phase A, configure Spring Security as a stateless bearer-token resource server that verifies RS256 signatures with an externally configured RSA public key. Externalize expected issuer and audience as well. Validate signature, issuer, audience, and expiration, with a fixed 60-second expiration clock skew. Do not create or rely on HTTP sessions, use OIDC discovery or remote JWKS retrieval, or require a running identity provider. Convert exact string values in the `roles` claim (`ADMIN`, `READER`) to `ROLE_ADMIN` and `ROLE_READER`. Permit registration only to ADMIN; permit retrieval to ADMIN or READER; deny access by default to every other request, role, and route.
- **Rationale**: This provides locally verifiable JWT authentication while reusing Spring Security's JWT verification rather than implementing token parsing or cryptography. Spring Security's default JWT converter maps scopes to `SCOPE_` authorities, so explicit role mapping is required. Externalized trust settings permit local configuration without baking keys or credentials into source. Stateless processing and deny-by-default authorization avoid server-side authentication state and accidental access grants.
- **Alternatives considered**: Application-managed users/passwords (out of scope); trusting unverified JWT claims or writing custom cryptographic verification (unsafe and unnecessary); OIDC discovery/remote JWKS (deferred with production identity-provider integration); treating OAuth scopes as roles (does not match the approved `roles` claim).
- **Test approach**: Test signature acceptance and rejection using locally generated ephemeral RSA key pairs; validate issuer, audience, expiration, and the 60-second skew boundary; test exact role mapping, malformed or missing roles, stateless behavior, and deny-by-default endpoint authorization. Tests must be written and shown failing before the corresponding implementation tasks. Local API verification uses developer-held local signing material; no token-generation API is exposed, and private keys or credentials are never committed.
- **Deferred to Phase B**: Production key lifecycle, real identity-provider integration, OIDC discovery, deployment, CI/CD, and cloud infrastructure.

### Use RFC 9457 Problem Details for API errors

- **Decision**: Return `application/problem+json` for all API errors, including request validation, duplicate codes, unknown UUIDs, authentication/authorization failures, and unexpected HTTP 500 failures. Include a stable top-level `errorCode` extension and a documented `errors` extension for invalid fields. Do not echo submitted values, tokens, exception messages, stack traces, SQL, or other internal details. Use a generic title/detail for 500 responses and retain diagnostic details only in protected server logs.
- **Rationale**: RFC 9457 provides a standard machine-readable shape; a stable extension code lets clients branch without parsing human-facing text. Spring MVC supports `ProblemDetail` and centralized exception handling, while authentication failures require matching security entry-point and access-denied handlers.
- **Alternatives considered**: Per-endpoint ad hoc error JSON (inconsistent); plain text errors (not machine-readable); dynamic exception text or raw validation inputs (unstable and may disclose sensitive/internal information).
- **Stable `errorCode` catalog**:
  - `INVALID_REQUEST` — malformed request representation (400).
  - `REQUEST_VALIDATION_FAILED` — request fields fail validation (400; may include field-level `errors`).
  - `INVALID_MUNICIPALITY_ID` — path identifier is not a UUID (400).
  - `UNAUTHENTICATED` — bearer token is missing or invalid (401).
  - `FORBIDDEN` — authenticated principal lacks an allowed role (403).
  - `MUNICIPALITY_NOT_FOUND` — UUID does not identify a municipality (404).
  - `MUNICIPALITY_CODE_CONFLICT` — normalized code already exists (409).
  - `INTERNAL_ERROR` — unexpected server failure (500); response content is sanitized and does not expose implementation details.

### Test PostgreSQL behavior with Testcontainers

- **Decision**: Use focused JUnit/Mockito tests for normalization, validation, mapping, and application behavior; API/security tests for status and role policy; and Testcontainers PostgreSQL integration tests for migrations, persistence constraints, and concurrent duplicate registration.
- **Rationale**: The production database engine and its unique-constraint behavior are part of the concurrency guarantee. An in-memory substitute alone would not prove PostgreSQL behavior.
- **Alternatives considered**: H2-only integration tests (different database semantics); mock-only persistence tests (cannot establish actual constraints or transaction behavior); a shared developer database (less isolated and reproducible).

## References

- [PostgreSQL constraints](https://www.postgresql.org/docs/current/ddl-constraints.html) — unique, check, not-null, and primary-key constraints.
- [Spring Data JPA reference](https://docs.spring.io/spring-data/jpa/reference/) — repository support for Jakarta Persistence.
- [Flyway documentation](https://documentation.red-gate.com/flyway) — version-controlled SQL migrations and migration execution.
- [Spring Security OAuth2 Resource Server JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html) — JWT signature validation, decoder configuration, validators, and authority mapping.
- [Spring MVC error responses](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html) — RFC 9457 `ProblemDetail` support.
- [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457.html) — Problem Details for HTTP APIs.
- [Testcontainers PostgreSQL module](https://java.testcontainers.org/modules/databases/postgres/) — PostgreSQL container support for integration tests.
