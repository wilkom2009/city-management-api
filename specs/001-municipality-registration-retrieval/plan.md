# Implementation Plan: Municipality Registration and Retrieval

**Branch**: `learning/spec-kit-from-scratch`

**Date**: 2026-12-15

**Spec**: [spec.md](./spec.md)

**Status**: Approved for task decomposition

**Approval Date**: 2026-12-15

**Input**: Approved feature specification and project guidance in
`AGENTS.md` and `.specify/memory/constitution.md`.

**Implementation Restrictions**: Pending identity provider and
JWT configuration decisions require explicit human approval before
the affected tasks can be implemented. The initial API version
(`/api/v1`) and municipality name policy are approved.

## Summary

Expose a versioned REST API for ADMIN users to register municipalities and for ADMIN or READER users to retrieve them by UUID. Use the existing Java 21 / Spring Boot 4.2.0 application, Spring Data JPA, PostgreSQL, and Flyway. Normalize and validate input before persistence, and rely on a PostgreSQL unique constraint over the normalized code as the final authority for concurrent duplicate registrations. Replace the skeleton's H2 runtime database and H2 Console with the PostgreSQL stack. Secure the API as a stateless OAuth2 resource server for signed JWT bearer tokens, with roles taken from the `roles` claim and deny-by-default authorization. Return sanitized RFC 9457 Problem Details with stable `errorCode` values.

The identity provider and its provider-specific configuration remain pending decisions. The initial `/api/v1` route version is approved; compatibility and deprecation policy are deferred. The municipality name policy is approved as Unicode code-point validation with no additional normalization. This plan does not generate implementation tasks or change application code.

## Technical Context

**Language/Version**: Java 21; current project parent is Spring Boot 4.2.0.

**Primary Dependencies**: Keep Spring MVC; replace `spring-boot-h2console` and H2 with Spring Data JPA, PostgreSQL JDBC, and Flyway. Add Spring Security OAuth2 Resource Server/JWT and Bean Validation as needed. Use Spring Boot dependency management rather than selecting independent library versions. H2 Console is not part of the target runtime or test stack.

**Storage**: PostgreSQL; schema changes are versioned Flyway SQL migrations.

**Testing**: JUnit Jupiter and Mockito for focused unit tests; Spring MVC/security tests for API behavior; Testcontainers PostgreSQL for persistence and concurrency integration tests.

**Target Platform**: JVM service, Java 21.

**Project Type**: Modular monolith / versioned REST API.

**Performance Goals**: No latency, throughput, or load target is defined in the approved specification. Do not claim or introduce one without approval.

**Constraints**: Only municipality registration and retrieval are in scope. No update, deletion, listing, pagination, or internal user management. Authentication is stateless: do not create or use an HTTP session; each request must present a valid signed JWT bearer token. Authorization is deny-by-default, allowing only the specified roles on the two feature operations and denying all other routes unless separately approved. The identity provider and its configuration are pending. The initial public API version is `/api/v1`; compatibility and deprecation policy are deferred.

**Scale/Scope**: One Municipality aggregate, one database table, and two API operations. User population, deployment topology, and expected record/request volumes are not specified.

### Assumptions and pending decisions

- **Pending — identity provider/configuration**: Select the provider and approve issuer/JWKS discovery settings, audience validation, accepted signing algorithms, key rotation expectations, token lifetime/clock-skew policy, and environment-specific configuration. Do not embed provider URLs, keys, or credentials in the plan or source.
- **Assumption — stateless JWT and authorization**: Validate the bearer token signature and standard time claims; validate issuer and audience according to the provider configuration once approved. Do not create server-side sessions. Map only exact `roles` claim values (`ADMIN`, `READER`) to authorities; a missing, malformed, or unrecognized role grants no feature access. Require ADMIN for registration and ADMIN or READER for retrieval; all other routes are denied by default. Confirm the `roles` array shape with the selected provider before implementation.
- **Assumption — code normalization**: Trim surrounding whitespace, reject non-ASCII input before uppercasing with `Locale.ROOT`, require 6–10 ASCII alphanumeric characters, then persist uppercase. This prevents Unicode case folding from turning a non-ASCII input into an accepted ASCII code.
- **Approved — municipality name policy**: Count Unicode code points (not UTF-16 code units) for the 2–150 boundary after trimming. Accept Unicode letters, internal U+0020 spaces, ASCII apostrophe (`'`), and ASCII hyphen-minus (`-`). Preserve letter case and apply no additional Unicode normalization. Reject decomposed combining marks, curly apostrophes, and non-ASCII dash variants.
- **Assumption — HTTP and error contract**: Return HTTP 201 and a `Location` header for successful registration; use 400 for invalid requests, 401 for missing/invalid authentication, 403 for insufficient role, 404 for an unknown UUID, 409 for a duplicate code, and sanitized 500 for unexpected failures. Every error response uses `application/problem+json` and one stable `errorCode`: `INVALID_REQUEST`, `REQUEST_VALIDATION_FAILED`, `INVALID_MUNICIPALITY_ID`, `UNAUTHENTICATED`, `FORBIDDEN`, `MUNICIPALITY_NOT_FOUND`, `MUNICIPALITY_CODE_CONFLICT`, or `INTERNAL_ERROR`.
- **Approved — API initial version**: `/api/v1` is the initial public API version. Compatibility and deprecation policy are deferred.

## Constitution Check

### Pre-design gate

| Principle                                        | Assessment                                                                                                                                                                                                                                |
| ------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| I. Modular Monolith and Feature-Owned Boundaries | Pass. Organize municipality code under a feature package with domain, application, API, and persistence responsibilities; keep security configuration in the application security boundary.                                               |
| II. SOLID, KISS, and YAGNI                       | Pass. One aggregate, two operations, one table, and only the explicitly requested dependencies/features.                                                                                                                                  |
| III. Test-Driven Development                     | Pass as an implementation constraint. Behavior changes will use focused Red-Green-Refactor tests, including concurrent duplicate registration and authorization cases.                                                                    |
| IV. Security by Design                           | Pass. Validate signed JWTs on each request without server-side sessions; deny by default, authorize least-privilege roles per operation, validate inputs, and return sanitized errors with stable codes. Provider details remain pending. |
| V. Database Integrity and Versioned Migrations   | Pass. Replace H2/H2 Console with PostgreSQL, use Flyway, and enforce normalized code uniqueness in PostgreSQL, not only in application pre-checks.                                                                                        |
| VI. Human Approval for Significant Decisions     | Pass with approval gate. Identity-provider/JWT configuration and migration details remain pending; `/api/v1` and the Unicode name policy are approved.                                                                                 |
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

`tasks.md` is intentionally not created; task decomposition belongs to the later `/speckit-tasks` phase.

### Source Code (repository root)

```text
src/
├── main/
│   ├── java/com/wilkom/citymanagementapi/
│   │   ├── municipality/
│   │   │   ├── api/
│   │   │   ├── application/
│   │   │   ├── domain/
│   │   │   └── infrastructure/persistence/
│   │   └── security/
│   └── resources/
│       └── db/migration/
└── test/
    └── java/com/wilkom/citymanagementapi/
        ├── municipality/
        │   ├── api/
        │   ├── application/
        │   └── infrastructure/persistence/
        └── security/
```

**Structure Decision**: Follow the constitution’s feature-owned modular monolith boundary. Keep municipality API, application, domain, and persistence concerns together under `municipality`; security configuration is cross-cutting and belongs in the root `security` package. Put versioned SQL migrations in Spring Boot’s standard `db/migration` resource path. The current repository contains only the Spring Boot entry point and context-load test, so this is a proposed feature structure rather than an extension of existing domain packages.

## Complexity Tracking

No constitution violations require justification.
