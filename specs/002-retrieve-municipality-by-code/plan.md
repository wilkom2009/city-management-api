# Implementation Plan: Retrieve Municipality by Business Code

**Branch**: `learning/spec-kit-from-scratch`

**Date**: 2026-12-17

**Spec**: [spec.md](./spec.md)

**Status**: Approved

**Approval Date**: 2026-12-18

**Input**: Approved feature specification, existing feature 001 artifacts and implementation, `AGENTS.md`, and `.specify/memory/constitution.md`.

## Summary

Add `GET /api/v1/municipalities/by-code/{code}` without changing registration or UUID-based retrieval. Reuse `Municipality` as the authoritative code validator and normalizer, query the existing unique `municipality.code` column through the existing repository, and map the result with the existing response and not-found conventions. Add one application exception and one API error code for invalid codes, plus an exact security matcher for the new two-segment route. No database, migration, dependency, domain entity, response shape, or feature 001 contract change is required.

## Technical Context

**Language/Version**: Java 21; Spring Boot 4.2.0.

**Primary Dependencies**: Existing Spring MVC, Spring Data JPA, Spring Security OAuth2 Resource Server/JWT, Bean Validation, Lombok, and PostgreSQL/Flyway. No new dependency is required.

**Storage**: Existing PostgreSQL `municipality` table and unique, canonical `code` column. Add a repository query by code; add no table, column, index, constraint, or Flyway migration because the existing unique constraint already supplies the required indexed key.

**Testing**: JUnit Jupiter and Mockito for domain/application tests; Spring MockMvc for API, routing, and security tests; Testcontainers PostgreSQL for persistence verification. Continue full verification with `./mvnw clean test`.

**Target Platform**: JVM REST service on Java 21.

**Project Type**: Modular monolith / versioned REST API.

**Performance Goals**: No new latency, throughput, or load target is approved. Use the existing uniqueness-backed PostgreSQL lookup rather than loading or scanning municipalities.

**Constraints**: Preserve the approved feature 001 registration and UUID retrieval contracts. The complete `/by-code/{code}` route must be distinct from `/{id}`; the incomplete `/by-code` path remains an invalid UUID request. Apply the existing exact ADMIN/READER retrieval authorization, deny-by-default behavior, stateless JWT validation, and sanitized Problem Details. Add no mutation, listing, pagination, user-management, or dependency.

**Scale/Scope**: One read operation added to the existing Municipality aggregate. No entity lifecycle or schema change.

## Impact Analysis

### Domain

- Reuse `Municipality.isValidCode` and the constructor's trimming/uppercase behavior as the single authority for code rules.
- Extract or expose a small normalization operation on `Municipality` so lookup and construction cannot drift. Do not introduce a separate `MunicipalityCode` class or value-object graph.
- Keep UUID, code, and name invariants unchanged.

### Persistence

- Add an exact `findByCode(String normalizedCode)` query to the existing `MunicipalityRepository`.
- Use the existing normalized-code unique constraint/index; no pre-check and no migration are necessary.
- Preserve registration conflict behavior and ensure code lookup performs no write.

### Application and API

- Extend `MunicipalityRetrievalService` with code-based retrieval, validating and normalizing before repository access and reusing `MunicipalityNotFoundException` for a valid unknown code.
- Add the controller route next to UUID retrieval. The route's static `by-code` prefix makes a complete two-segment request select the code handler; keep the existing UUID handler and its invalid-UUID behavior for `/by-code`.
- Add `InvalidMunicipalityCodeException` in the municipality application exception package and map it to HTTP 400 with `INVALID_MUNICIPALITY_CODE`.
- Reuse `MunicipalityResponse`; successful responses remain exactly `{ id, code, name }`.
- Reuse the existing `MUNICIPALITY_NOT_FOUND` 404 mapping for valid unknown codes. Do not expose raw input in errors.

### Security

- Add an exact GET matcher for `/api/v1/municipalities/by-code/*` with the existing ADMIN/READER roles.
- Keep registration ADMIN-only and UUID retrieval ADMIN/READER.
- Do not replace exact matchers with a broad `/**` grant; all other routes remain denied.
- Authentication and authorization execute before municipality disclosure for known and unknown codes.

### Existing Tests and Feature 001

- Extend domain tests if the normalization operation is extracted, proving accepted case/whitespace and rejected lengths, punctuation, internal whitespace, and non-ASCII input.
- Extend service tests to prove canonical repository input, not-found behavior, and no UUID-path regression.
- Extend PostgreSQL integration tests to prove lookup of an existing normalized code.
- Extend API tests for ADMIN/READER success, result equality across code and UUID lookups, invalid versus unknown codes, whitespace-only encoded input, and the incomplete `/by-code` UUID behavior.
- Extend security tests for unauthenticated and unauthorized code lookup without disclosure.
- Extend the shared error-handler test for `INVALID_MUNICIPALITY_CODE`.
- Update the existing route-scope test because a third route will make its feature-001-only exact-route assertion obsolete. Assert that feature 001's two routes remain unchanged and that the cumulative feature 002 contract and implemented routes match.
- Keep all feature 001 acceptance tests intact and running.

## Constitution Check

### Pre-design gate

| Principle                                        | Assessment                                                                                                                                                                                            |
| ------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| I. Modular Monolith and Feature-Owned Boundaries | Pass. All municipality changes stay in the existing feature layers; invalid-code business exceptions remain feature-owned, while shared HTTP error codes/handling stay in `infrastructure.api.error`. |
| II. SOLID, KISS, and YAGNI                       | Pass. Reuse existing service, repository, mapper, response, and security mechanisms. No new aggregate, value-object class, abstraction, or dependency.                                                |
| III. Test-Driven Development                     | Pass as an implementation constraint. Tasks must add focused failing tests first for service, API, error, persistence, routing, and security behavior, then make the smallest implementation change.  |
| IV. Security by Design                           | Pass. Exact ADMIN/READER matching, deny-by-default behavior, validation before lookup, non-disclosing auth behavior, and sanitized errors are required.                                               |
| V. Database Integrity and Versioned Migrations   | Pass. No schema change is made; the existing unique normalized-code constraint remains authoritative and supports indexed lookup.                                                                     |
| VI. Human Approval for Significant Decisions     | Pass. The path, statuses, error codes, roles, and preserved feature 001 behavior are approved in the specification. Plan approval is still required before implementation.                            |
| VII. Evidence-Based Completion                   | Pass. Quickstart validation requires targeted tests plus the prescribed `./mvnw clean test`; this planning phase makes no completion claim.                                                           |

No constitution violation is identified.

### Post-design gate

| Principle                                        | Assessment                                                                                                                                                                                  |
| ------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| I. Modular Monolith and Feature-Owned Boundaries | Pass. The designed touchpoints extend only existing responsibility-oriented packages.                                                                                                       |
| II. SOLID, KISS, and YAGNI                       | Pass. The cumulative design adds one route, one repository query, one service operation, one application exception, one enum value, and narrow tests; it adds no abstraction or dependency. |
| III. Test-Driven Development                     | Pass. The quickstart identifies externally observable tests and explicitly preserves the complete feature 001 suite.                                                                        |
| IV. Security by Design                           | Pass. The contract documents exact role requirements and the security plan rejects broader path grants.                                                                                     |
| V. Database Integrity and Versioned Migrations   | Pass. The data model confirms no schema or write path change; canonical uniqueness remains unchanged.                                                                                       |
| VI. Human Approval for Significant Decisions     | Pass. No unapproved architectural or public-contract choice is introduced.                                                                                                                  |
| VII. Evidence-Based Completion                   | Pass. Verification is reproducible and the implementation remains explicitly unexecuted.                                                                                                    |

No post-design constitution violation is identified.

## Project Structure

### Documentation (this feature)

```text
specs/002-retrieve-municipality-by-code/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    └── openapi.yaml
```

### Source Code (repository root)

```text
src/
├── main/
│   ├── java/com/wilkom/citymanagementapi/
│   │   ├── municipality/
│   │   │   ├── api/controller/
│   │   │   ├── api/response/
│   │   │   ├── application/exception/
│   │   │   ├── application/service/
│   │   │   ├── domain/
│   │   │   └── infrastructure/persistence/
│   │   ├── infrastructure/api/error/
│   │   └── security/
│   └── resources/db/migration/        # no feature 002 migration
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

**Structure Decision**: Extend the existing package-by-feature modular monolith in place. No new package is needed; shared error handling remains in root infrastructure and feature-specific exceptions remain in the Municipality application layer.

## Complexity Tracking

No constitution violations require justification.
