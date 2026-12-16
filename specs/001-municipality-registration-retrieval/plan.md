# Implementation Plan: Municipality Registration and Retrieval

**Branch**: `learning/spec-kit-from-scratch`

**Date**: 2026-12-15

**Spec**: [spec.md](./spec.md)

**Status**: Approved for task decomposition

**Approval Date**: 2026-12-15

**Input**: Approved feature specification and project guidance in
`AGENTS.md` and `.specify/memory/constitution.md`.

**Implementation Scope**: Phase A covers complete application development
and end-to-end local verification with locally generated RS256 JWTs.
Phase B defers deployment, CI/CD, cloud infrastructure, production key
management, and real identity-provider integration.

## Summary

Expose a versioned REST API for ADMIN users to register municipalities and for ADMIN or READER users to retrieve them by UUID. Use the existing Java 21 / Spring Boot 4.2.0 application, Spring Data JPA, PostgreSQL, and Flyway. Normalize and validate input before persistence, and rely on a PostgreSQL unique constraint over the normalized code as the final authority for concurrent duplicate registrations. Replace the skeleton's H2 runtime database and H2 Console with the PostgreSQL stack. Secure the API as a stateless OAuth2 resource server accepting locally generated RS256 JWTs. Load the verification public key, issuer, and audience from external configuration; validate signature, issuer, audience, and expiration with 60 seconds of clock skew; map exact `roles` values to `ROLE_ADMIN` and `ROLE_READER`; and deny access by default. Return sanitized RFC 9457 Problem Details with stable `errorCode` values.

Phase A requires neither OIDC discovery nor a running identity provider and does not expose a token-generation API. Private keys and credentials must never be committed. Phase B explicitly defers deployment, CI/CD, cloud infrastructure, production key management, and real identity-provider integration. The initial `/api/v1` route version is approved; compatibility and deprecation policy are deferred. The municipality name policy is approved as Unicode code-point validation with no additional normalization. This plan does not change application code.

## Technical Context

**Language/Version**: Java 21; current project parent is Spring Boot 4.2.0.

**Primary Dependencies**: Keep Spring MVC; replace `spring-boot-h2console` and H2 with Spring Data JPA, PostgreSQL JDBC, and Flyway. Add Spring Security OAuth2 Resource Server/JWT and Bean Validation as needed. Use Spring Boot dependency management rather than selecting independent library versions. H2 Console is not part of the target runtime or test stack. Use Spring Security's RSA public-key JWT decoder with RS256; do not configure issuer discovery or a remote JWK set for Phase A.

**Java Coding Conventions**: Follow `AGENTS.md`: prefer records for immutable domain models, DTOs, commands, and results; enforce invariants in record constructors; use Lombok to reduce boilerplate; use `@RequiredArgsConstructor` for constructor injection, `@Slf4j` for logging, and `@Getter` with controlled constructors for JPA entities. Do not use `@Data` on JPA entities or add unnecessary setters.

**Storage**: PostgreSQL; schema changes are versioned Flyway SQL migrations.

**Testing**: JUnit Jupiter and Mockito for focused unit tests; Spring MVC/security tests for API behavior and locally signed JWT validation; Testcontainers PostgreSQL for persistence and concurrency integration tests. Security tests must follow Red-Green-Refactor, including real signature verification, issuer/audience/expiration failures, and the 60-second expiration-skew boundary.

**Target Platform**: JVM service, Java 21.

**Project Type**: Modular monolith / versioned REST API.

**Performance Goals**: No latency, throughput, or load target is defined in the approved specification. Do not claim or introduce one without approval.

**Constraints**: Only municipality registration and retrieval are in scope. No update, deletion, listing, pagination, or internal user management. Phase A uses locally generated RS256 JWTs and requires external configuration for the public key, issuer, and audience. Validate signature, issuer, audience, and expiration with a fixed 60-second clock skew. Map only exact `roles` array values `ADMIN` and `READER` to `ROLE_ADMIN` and `ROLE_READER`. Authentication is stateless: do not create or use an HTTP session. Authorization is deny-by-default, allowing only the specified roles on the two feature operations and denying all other routes. Do not expose a token-generation API, commit private keys or credentials, require OIDC discovery, or require a running identity provider for local development. Phase B defers deployment, CI/CD, cloud infrastructure, production key management, and real identity-provider integration. The initial public API version is `/api/v1`; compatibility and deprecation policy are deferred.

**Scale/Scope**: One Municipality aggregate, one database table, and two API operations. User population, deployment topology, and expected record/request volumes are not specified.

### Assumptions and pending decisions

- **Approved — local JWT verification**: Use RS256 only, with the verification public key, expected issuer, and expected audience supplied through external configuration properties `security.jwt.public-key`, `security.jwt.issuer`, and `security.jwt.audience`. Validate signature, issuer, audience, and expiration; allow a fixed 60 seconds of clock skew for expiration validation. Do not use OIDC discovery or remote JWKS retrieval in Phase A.
- **Approved — local test credentials**: Tests may create ephemeral key pairs and locally sign tokens. Any key used for manual local API verification remains developer-owned and outside committed source; never commit private keys or credentials. Token creation is test/developer tooling only, never an API endpoint.
- **Approved — stateless JWT and authorization**: Do not create server-side sessions. Treat `roles` as a collection of exact strings and map `ADMIN` to `ROLE_ADMIN`, `READER` to `ROLE_READER`; a missing, malformed, or unrecognized role grants no feature access. Require ADMIN for registration and ADMIN or READER for retrieval; all other routes are denied by default.
- **Deferred — Phase B integration**: Production key lifecycle and real identity-provider integration (including OIDC discovery), deployment, CI/CD, and cloud infrastructure are outside Phase A.
- **Assumption — code normalization**: Trim surrounding whitespace, reject non-ASCII input before uppercasing with `Locale.ROOT`, require 6–10 ASCII alphanumeric characters, then persist uppercase. This prevents Unicode case folding from turning a non-ASCII input into an accepted ASCII code.
- **Approved — municipality name policy**: Count Unicode code points (not UTF-16 code units) for the 2–150 boundary after trimming. Accept Unicode letters, internal U+0020 spaces, ASCII apostrophe (`'`), and ASCII hyphen-minus (`-`). Preserve letter case and apply no additional Unicode normalization. Reject decomposed combining marks, curly apostrophes, and non-ASCII dash variants.
- **Assumption — HTTP and error contract**: Return HTTP 201 and a `Location` header for successful registration; use 400 for invalid requests, 401 for missing/invalid authentication, 403 for insufficient role, 404 for an unknown UUID, 409 for a duplicate code, and sanitized 500 for unexpected failures. Every error response uses `application/problem+json` and one stable `errorCode`: `INVALID_REQUEST`, `REQUEST_VALIDATION_FAILED`, `INVALID_MUNICIPALITY_ID`, `UNAUTHENTICATED`, `FORBIDDEN`, `MUNICIPALITY_NOT_FOUND`, `MUNICIPALITY_CODE_CONFLICT`, or `INTERNAL_ERROR`.
- **Approved — API initial version**: `/api/v1` is the initial public API version. Compatibility and deprecation policy are deferred.

## Constitution Check

### Pre-design gate

| Principle                                        | Assessment                                                                                                                                                                                                                                |
| ------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| I. Modular Monolith and Feature-Owned Boundaries | Pass. Organize municipality code under a feature package with domain, application, API, and persistence responsibilities; keep security configuration in the root `security` package.                                                       |
| II. SOLID, KISS, and YAGNI                       | Pass. One aggregate, two operations, one table, and only the explicitly requested dependencies/features.                                                                                                                                  |
| III. Test-Driven Development                     | Pass as an implementation constraint. Behavior changes will use focused Red-Green-Refactor tests, including concurrent duplicate registration and authorization cases.                                                                    |
| IV. Security by Design                           | Pass. Validate RS256 signatures, issuer, audience, and expiration with 60 seconds of skew; use stateless, deny-by-default authorization, least-privilege role mapping, input validation, and sanitized errors. |
| V. Database Integrity and Versioned Migrations   | Pass. Replace H2/H2 Console with PostgreSQL, use Flyway, and enforce normalized code uniqueness in PostgreSQL, not only in application pre-checks.                                                                                        |
| VI. Human Approval for Significant Decisions     | Pass. Local RS256 validation and its issuer, audience, role mapping, and skew are approved. Production identity-provider integration and infrastructure are explicitly deferred; `/api/v1` and the Unicode name policy are approved. |
| VII. Evidence-Based Completion                   | Pass. The quickstart defines reproducible Maven and Testcontainers validation. No implementation verification is claimed by this planning-only change.                                                                                    |

No constitution violations are identified. The pending decisions are explicit approval gates, not silently selected implementation details.

## Project Structure

### Documentation (this feature)

```text
specs/001-municipality-registration-retrieval/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    └── openapi.yaml
```

`tasks.md` contains the approved task decomposition and is maintained separately; synchronize affected source paths in place rather than regenerating the artifact.

### Source Code (repository root)

```text
src/
├── main/
│   ├── java/com/wilkom/citymanagementapi/
│   │   ├── municipality/
│   │   │   ├── api/
│   │   │   │   ├── controller/
│   │   │   │   ├── request/
│   │   │   │   └── response/
│   │   │   ├── application/
│   │   │   │   ├── command/
│   │   │   │   ├── exception/
│   │   │   │   ├── result/
│   │   │   │   └── service/
│   │   │   ├── domain/
│   │   │   └── infrastructure/persistence/
│   │   ├── infrastructure/api/error/
│   │   └── security/
│   └── resources/
│       └── db/migration/
└── test/
    └── java/com/wilkom/citymanagementapi/
        ├── infrastructure/api/error/
        ├── municipality/
        │   ├── api/controller/
        │   ├── application/service/
        │   ├── domain/
        │   └── infrastructure/persistence/
        └── security/
```

Create subpackages only when they represent implemented responsibilities; do not create empty packages. **Structure Decision**: Follow the constitution’s feature-owned modular monolith boundary. Keep municipality API, application, domain, and persistence concerns together under `municipality`; put shared API error codes, ProblemDetail creation, and the `GlobalRestExceptionHandler` in root `infrastructure.api.error`. The global handler maps feature exceptions while business exceptions remain under `municipality.application.exception`. Security configuration is cross-cutting and belongs in the root `security` package. Put versioned SQL migrations in Spring Boot’s standard `db/migration` resource path.

## Complexity Tracking

No constitution violations require justification.
