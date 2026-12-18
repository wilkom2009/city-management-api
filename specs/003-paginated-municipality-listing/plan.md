# Implementation Plan: Paginated Municipality Listing

**Branch**: `learning/spec-kit-from-scratch` | **Date**: 2026-12-18 | **Approved**: 2026-12-19 | **Spec**: [spec.md](./spec.md)

**Status**: Approved

**Authorization Boundary**: The functional specification and this technical plan were
explicitly approved on 2026-12-19. This approval does not authorize implementation.
Implementation may start only after the revised analysis gate passes and the human
approver separately requests implementation.

**Input**: Feature 003 specification, existing feature 001 and 002 implementation and historical artifacts, `AGENTS.md`, and `.specify/memory/constitution.md`.

## Summary

Extend `GET /api/v1/municipalities` without changing registration, UUID retrieval, or business-code retrieval. Parse and validate scalar query parameters as a single municipality-listing request, parse non-duplicated repeated `sort` fields in supplied order, and execute filtering, sorting, and pagination in PostgreSQL through Spring Data JPA. Use a sorted `PageRequest`, `Pageable`, and `Page` for native offset pagination; validate `page × size <= 2,147,483,647` before repository access. Use one filtering-only JPA `Specification` for the two optional literal filters, and rely on Spring Data JPA's verified `Sort.Order.ignoreCase()` translation for case-insensitive name sorting. Append code ascending only when supplied criteria omit code. Reuse the existing municipality mapper, entity, table, security policy, response fields, and sanitized `INVALID_REQUEST` Problem Details. Add a separately invoked PostgreSQL seed script outside Flyway, with deterministic UUID/code/name identity, collision-safe inserts, explicit finite-namespace exhaustion failure, and no destructive operations. Normal invocations retain the full 100,000,000-candidate namespace; isolated tests may supply a validated upper-ordinal override to exercise exhaustion without generating exhaustive data.

## Technical Context

**Language/Version**: Java 21.

**Primary Dependencies**: Spring Boot 4.2.0; Spring Data JPA 4.2.0; Spring Data Commons 4.2.0; Spring MVC 7.1.0; Hibernate ORM 7.4.15.Final; Jakarta Bean Validation and Persistence; Spring Security OAuth2 Resource Server/JWT; Lombok. No new dependency is required.

**Storage**: Existing PostgreSQL `municipality` table and Flyway V1 schema. No schema, column, constraint, index, or migration change is planned.

**Testing**: JUnit Jupiter, Mockito, Spring MockMvc, Spring Security Test, Testcontainers PostgreSQL, and SnakeYAML contract/route checks. Full verification uses `./mvnw clean test`.

**Target Platform**: Java 21 JVM REST service backed by PostgreSQL.

**Project Type**: Modular monolith / versioned REST API.

**Performance Goals**: No new request-volume or latency target is approved. Keep filtering, ordering, counting, offset application, and page-content selection in the database; do not load the collection into application memory.

**Constraints**: Preserve feature 001 and 002 routes, payloads, validation, normalization, authorization, and sanitized errors. Only `GET /api/v1/municipalities` is added. `page` is zero-based and within the Java integer range (`0..2,147,483,647`); `size` is `1..100`; the resulting offset MUST also be `<= 2,147,483,647`, validated without multiplication overflow before repository execution. Malformed, missing-value, or repeated `page`, `size`, `codePrefix`, or `nameContains` parameters return 400. Repeated `sort` values are intentionally valid, but each field (`code`, `name`) may occur at most once. `sort` tokens are exact `code` or `name` plus case-insensitive `asc`/`desc`, with no extra delimiters or whitespace around tokens; omitted sort means code ascending, while an explicitly blank value is invalid. Non-blank filters are literal and unchanged. The application must issue no write for listing. Historical feature 001 and 002 artifacts must remain unchanged.

**Scale/Scope**: One read endpoint added to the Municipality feature, transient request/result types, a repository executor capability, a focused specification, error mapping, a cumulative contract, regression tests, and one explicitly invoked development seed script.

## Constitution Check

### Pre-design gate

| Principle | Assessment |
|---|---|
| I. Modular Monolith and Feature-Owned Boundaries | Pass. Listing remains inside the Municipality feature. Request/response types stay in API packages, query records and orchestration stay in the application layer, persistence filtering stays in `infrastructure.persistence`, and shared error mapping remains in root infrastructure. |
| II. SOLID, KISS, and YAGNI | Pass. Reuse native sorted `Pageable`, `Page`, one filtering-only specification, repository execution, mapper, entity, security, and Problem Details. No criteria-ordering framework, cache, cursor layer, generic search framework, or dependency is added. |
| III. Test-Driven Development | Pass as an implementation constraint. Tasks must first add failing focused tests for parsing, application orchestration, SQL-backed filtering/ordering/paging, API behavior, security, errors, route/contract scope, and seed behavior. |
| IV. Security by Design | Pass. The collection path gets an exact ADMIN/READER GET matcher; all other paths remain denied. Authentication and authorization precede parameter evaluation and data access. Filter text is never concatenated into SQL, values are not echoed in errors, and listing is read-only. |
| V. Database Integrity and Versioned Migrations | Pass. No schema or migration change is needed. Literal filtering and dynamic ordering operate on the existing columns; the seed uses non-destructive `INSERT ... ON CONFLICT DO NOTHING` semantics outside the migration path. |
| VI. Human Approval for Significant Decisions | Pass. The new endpoint, roles, query grammar, response metadata, no-schema-change approach, and preserved cumulative behavior follow the functional specification and technical plan explicitly approved on 2026-12-19. Implementation remains separately gated. |
| VII. Evidence-Based Completion | Pass. Planning produces no completion claim. The quickstart requires targeted TDD evidence, PostgreSQL integration, security/regression checks, contract checks, seed rerun verification, and a full wrapper test run. |

No pre-design constitution violation is identified.

### Post-design gate

| Principle | Assessment |
|---|---|
| I. Modular Monolith and Feature-Owned Boundaries | Pass. The concrete structure extends only existing responsibility-oriented Municipality packages and the shared error infrastructure. |
| II. SOLID, KISS, and YAGNI | Pass. The only additional persistence abstraction is one feature-local filtering specification; Spring Data's native pageable Sort owns ordering. There is no generic query framework. |
| III. Test-Driven Development | Pass. The quickstart maps all externally observable pagination, sort, filter, error, security, seed, and regression cases to focused evidence and the full suite. |
| IV. Security by Design | Pass. The contract documents exact authorization and sanitized 400/401/403 behavior; the design binds client text as values and escapes LIKE metacharacters. |
| V. Database Integrity and Versioned Migrations | Pass. The data model confirms no entity/schema change, and the seed cannot overwrite or delete existing rows and is outside Flyway. |
| VI. Human Approval for Significant Decisions | Pass. No unapproved technology, migration, public route, or broad authorization is introduced. The recorded approval does not itself authorize implementation. |
| VII. Evidence-Based Completion | Pass. Verification is reproducible and implementation remains explicitly outside this workflow. |

No post-design constitution violation is identified.

## Project Structure

### Documentation (this feature)

```text
specs/003-paginated-municipality-listing/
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
│   │   │   ├── api/request/
│   │   │   ├── api/response/
│   │   │   ├── application/command/
│   │   │   ├── application/exception/
│   │   │   ├── application/result/
│   │   │   ├── application/service/
│   │   │   ├── domain/
│   │   │   └── infrastructure/persistence/
│   │   ├── infrastructure/api/error/
│   │   └── security/
│   └── resources/db/migration/        # no feature 003 migration
└── test/
    └── java/com/wilkom/citymanagementapi/
        ├── infrastructure/api/error/
        ├── municipality/
        │   ├── api/controller/
        │   ├── api/request/
        │   ├── application/service/
        │   ├── infrastructure/persistence/
        │   └── domain/
        └── security/
scripts/
└── seed-municipalities.sql            # explicitly invoked; outside Flyway
```

**Structure Decision**: Extend the existing package-by-feature modular monolith. Create only packages or types that own concrete listing responsibilities: a Municipality query request/validator at the API boundary, a page response at the API boundary, feature-owned listing query/criteria records in the application layer if needed to separate validated values from HTTP lists, and one persistence specification. Tests mirror the production surfaces. The seed remains a top-level development script, not an application resource or migration.

## Impact Analysis

### Domain

- Reuse the existing `Municipality` record and `MunicipalityMapper`; no domain fields, rules, relationships, or transitions change.
- Treat normalized `code` as the stable ordering key and existing `name` as the case-insensitive sort key.

### Persistence

- Extend `MunicipalityRepository` with Spring Data's `JpaSpecificationExecutor`.
- Add a feature-local filtering-only specification that combines code-prefix and name-substring predicates with AND semantics, performs case-insensitive matching with database expressions, and escapes `\`, `%`, and `_`.
- Build `Sort` from the validated criteria and use `Sort.Order.ignoreCase()` for `name`; use regular orders for normalized `code`. Spring Data JPA 4.2.0 converts ignored-case string orders to `lower(property)` in its repository pageable query path.
- Use sorted `PageRequest` and `Pageable` so filtering, count, sorting, and page selection happen in the database. Return a Spring Data `Page`.
- Before calling the repository, ensure `page * size <= Integer.MAX_VALUE` using a division-based bound (`page <= Integer.MAX_VALUE / size`) or equivalent checked arithmetic. This is required because the JPA repository converts the long `Pageable` offset to an integer.
- Add no migration or index. Registration uniqueness and exact lookup behavior remain authoritative.

### Application and API

- Keep `MunicipalityRetrievalService` as the read application service and add a listing operation; do not expose the repository from the controller.
- Add a small listing request boundary that distinguishes omitted, one-value, and repeated scalar parameters. Defaults are `page=0` and `size=20`; duplicate `page`, `size`, `codePrefix`, or `nameContains` values and unusable values fail before repository access.
- Accept repeated `sort` values in order, but reject duplicate fields, blank values, incomplete criteria, extra components, unsupported fields, and invalid directions with sanitized `INVALID_REQUEST`. Omitted sort uses code ascending.
- Return a record containing `content`, `page`, `size`, `totalElements`, and `totalPages`; each content item reuses the existing `MunicipalityResponse`.
- Preserve the exact UUID route, static `/by-code/{code}` route, and POST route.

### Error Handling

- Map feature-owned listing query validation failures through the global handler to HTTP 400, `INVALID_REQUEST`, and a generic listing detail that does not echo raw values.
- Avoid `MethodArgumentTypeMismatchException` for these raw query values because its current mapping intentionally means `INVALID_MUNICIPALITY_ID` for UUID path conversion.
- Reuse sanitized 401, 403, and 500 behavior unchanged.

### Security

- Add an exact `GET /api/v1/municipalities` ADMIN/READER matcher. Keep POST ADMIN-only, retrieval ADMIN/READER, and deny-by-default behavior.
- Add collection security coverage proving invalid listing input is still subordinate to existing authentication/authorization behavior and denied requests never disclose municipality data.

### Cumulative Contract

- The feature 003 [OpenAPI contract](./contracts/openapi.yaml) is the cumulative public contract at version 1.2.0.
- It adds GET on `/api/v1/municipalities` and the page schema while retaining all feature 001 and 002 operations and schemas unchanged.
- Update route-scope testing to prove feature 001 is a subset of feature 002, feature 002 is a subset of feature 003, historical files are unchanged, and implemented routes match only the feature 003 cumulative contract.

### Direct and Indirect Regression Impact

| Area | Direct impact | Indirect regression risk / required evidence |
|---|---|---|
| Controller | Add collection GET and query parser/response mapping | Route selection for `/{id}`, `/by-code/{code}`, and POST must remain unchanged |
| Service/mapper | Add one read operation returning mapped page content | Existing UUID/code lookup and registration mapping remain byte-for-byte compatible |
| Repository | Add specification executor and list query | `findByCode`, registration save/flush, and uniqueness conflict behavior remain unchanged |
| SQL/JPA | Add lower/like filter predicates; use sorted `PageRequest` for order | Predicate escaping, collation-dependent case-insensitive sorting, code ties, metadata, and integer-bound offsets require PostgreSQL tests |
| Security | Add one exact collection matcher | Registration must remain ADMIN-only; UUID/code access and all excluded operations remain covered |
| Error handling | Add one listing-validation exception mapping | Existing UUID path conversion and invalid municipality-code errors must not be reclassified |
| Tests | Add list request, persistence, API, route, and collection-security coverage | Run all feature 001/002 tests and update only assertions whose exact cumulative route set intentionally changes |
| Development tooling | Add explicit seed script | Startup and Flyway must not invoke it; exact UUID/code/name recognition, collision skips, reruns, and explicit namespace-exhaustion failure preserve pre-existing rows; an isolated-test upper-ordinal override exercises exhaustion without changing the normal namespace |
| Historical artifacts | None | Features 001 and 002 specifications, plans, tasks, checklists, data models, quickstarts, and contracts remain unchanged |

## Complexity Tracking

No constitution violations require justification.
