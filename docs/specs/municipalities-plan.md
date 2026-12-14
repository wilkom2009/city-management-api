# Technical Implementation Plan - Municipality Feature

## Metadata

- Status: Approved
- Source specification: [Municipalities specification](municipalities-draft.md)
- Evolution: [CR-MUN-002](changes/CR-MUN-002.md)
- Related ADRs:
  - [ADR 001 - Application Architecture](../adr/001-application-architecture.md)
  - [ADR 002 - Database Strategy](../adr/002-database-strategy.md)
  - [ADR 003 - Cloud Deployment Strategy](../adr/003-cloud-deployment-strategy.md)

## 1. Objective and Scope

- Objective: Implement municipality creation and retrieval according to the approved specification.
- In scope:
  - Municipality code and name validation.
  - Server-generated immutable UUID identifiers.
  - PostgreSQL persistence and Flyway migrations.
  - Create and retrieve REST operations.
  - JWT authentication and role authorization.
  - Centralized RFC 9457 error handling.
  - Unit, security and PostgreSQL integration verification.
- Out of scope:
  - Updates, deletion, listing, filtering or pagination.
  - District and street relationships.
  - Internal user management or identity-provider selection.
  - Audit fields, lifecycle status or soft deletion.

## 2. Pre-implementation State and Prerequisites

- Verified current state:
  - The project uses Spring Boot `4.2.0`.
  - [pom.xml](../../pom.xml) declares Java `21`.
  - The local Java 21 toolchain is compatible with the project target.
  - The municipality domain, application create/retrieve operations, REST adapter, persistence model, Flyway V1 schema and RFC 9457 handling are implemented.
  - JPA, PostgreSQL, Flyway and Testcontainers are configured.
  - JWT authentication and role authorization remain pending under T08.
  - V1 currently stores municipality codes in `VARCHAR(6)` with a six-character format constraint.
- Technical prerequisites:
  - Verify the Java 21 Maven build before implementation.
  - Add only dependencies required for JPA, PostgreSQL, Flyway, Spring Security OAuth2 Resource Server and PostgreSQL integration tests.
  - Prepare PostgreSQL Testcontainers configuration before persistence-dependent tests.
  - Prepare the Flyway migration and database constraints before persistence verification.
- Blocking issues:
  - JWT issuer, JWKS endpoint and authority claims remain unresolved.
  - ECS Fargate HTTPS configuration remains unresolved at the deployment level.

## 3. Impacted and Reusable Components

| Component | Action | Evidence |
|-----------|--------|----------|
| [CityManagementApiApplication.java](../../src/main/java/com/wilkom/citymanagementapi/CityManagementApiApplication.java) | Reuse | Existing Spring Boot entry point |
| [pom.xml](../../pom.xml) | Verify Java 21 and add required dependencies | Existing Maven configuration |
| [application.yaml](../../src/main/resources/application.yaml) | Add profile-specific datasource and JWT configuration | Existing runtime configuration |
| Municipality feature package | Evolve | Implemented feature package requires CR-MUN-002 code-boundary changes |
| HTTP DTO and controller | Evolve | Existing approved REST contract remains unchanged; code validation is inherited from the domain |
| Domain representation | Evolve | Replace exact-six validation with inclusive 6-to-10 validation |
| JPA persistence representation | Evolve | Change code column mapping from length 6 to length 10 |
| Flyway migration | Evolve | Preserve V1 and add a forward V2 migration for existing databases |
| Security configuration | Create | Accepted Spring Security and JWT architecture |
| Central REST exception handler | Create | Project-wide RFC 9457 standard |

## 4. Proposed Technical Design

- Architecture:
  - Organize the feature as a package within the modular monolith.
  - Preserve separate HTTP, domain and persistence representations.
  - Keep HTTP concerns outside domain logic.
  - Avoid interfaces and abstractions without a concrete current need.
- Component responsibilities:
  - The HTTP adapter validates boundary data and maps approved DTO fields.
  - The application operation coordinates creation or retrieval.
  - The domain representation enforces code, name and identifier invariants.
  - The persistence representation maps municipality state to PostgreSQL.
- Data model:
  - Store `id`, normalized `code` and trimmed `name`.
  - Enforce municipality codes with 6 to 10 ASCII alphanumeric characters after trimming.
  - Enforce the 2-to-150-character name boundary consistently across domain validation, HTTP input and database constraints.
  - Generate an immutable UUID identifier.
  - Preserve municipality name letter case.
  - Allow duplicate names.
- API contract:
  - `POST /api/v1/municipalities`
  - `GET /api/v1/municipalities/{id}`
- Security:
  - Use a stateless OAuth2 JWT Resource Server.
  - Explicitly deny access by default.
  - Require `ADMIN` for creation and retrieval.
  - Require `READER` or `ADMIN` for retrieval.
  - Deny `READER` creation.

## 5. Requirements Mapping

| Requirement ID | Proposed Component |
|----------------|--------------------|
| REQ-MUN-001–008 | Create operation and domain code validation, including 6-to-10-character municipality codes |
| REQ-MUN-009–014 | Domain name validation and persistence |
| REQ-MUN-015 | UUID generation and immutable persistence |
| REQ-MUN-016–021 | Retrieve operation and REST controller |
| REQ-MUN-022–025 | Centralized validation, lookup and internal-error handling |
| REQ-MUN-026–028 | Centralized RFC 9457 and non-disclosing error handling |
| REQ-MUN-029–036 | Stateless JWT Resource Server and Problem Details security responses |
| REQ-MUN-037 | Deny-by-default Spring Security configuration |
| REQ-MUN-038 | Production ECS Fargate HTTPS verification |
| REQ-MUN-039 | Security integration tests |

## 6. Alternatives and Trade-offs

| Option | Benefits | Drawbacks | Recommendation |
|--------|----------|-----------|----------------|
| Application validation plus database constraints | Clear domain behavior and database guarantees | Validation exists at multiple boundaries | Recommended |
| Database normalized unique code column | Concurrency-safe uniqueness and explicit normalization | Constraint violations require application exception mapping | Recommended |
| Application duplicate check without a database constraint | Lower initial implementation cost | Cannot guarantee concurrent uniqueness | Reject |
| Separate HTTP, domain and persistence types | Prevents representation coupling | Requires mapping code | Required |
| Formal repository or use-case interfaces | Potential replacement flexibility | No current concrete need | Avoid |

## 7. Risks and Assumptions

| Item | Type | Impact | Proposed Resolution |
|------|------|--------|---------------------|
| Java 21 toolchain | Technical prerequisite | The implementation must compile and run with Java 21 | Verify Maven and Spring Boot behavior with the installed JDK |
| JWT issuer and JWKS configuration | Production blocker | Full JWT validation cannot be completed | Complete after identity-provider approval |
| PostgreSQL uniqueness under concurrency | Concurrency risk | Concurrent attempts must yield one success | Verify with PostgreSQL constraints and concurrency tests |
| V1-to-V2 migration with existing municipality data | Migration risk | The existing 6-character schema and constraint must be upgraded without rewriting or losing data | Preserve V1; add and test V2 against a database containing existing data |
| Mixed application/schema versions during deployment | Deployment compatibility risk | A new or old application instance may encounter a V1 or V2 schema depending on rollout order | Require backward-compatible rollout order and document supported version combinations; do not claim compatibility beyond verified combinations |
| Flyway rollback limitations | Operational risk | Flyway checksums and the deployment database may not support a safe application rollback after V2 | Document forward-fix recovery and rollback limitations; do not assume an inverse migration or schema rollback is sufficient |
| Unicode name validation | Assumption | Character counting or regex behavior could differ across application and database validation | Preserve consistent character-count semantics across layers and test approved Unicode boundaries and character classes |
| Production HTTPS | Deployment blocker | Production traffic must not use plain HTTP | Verify ECS Fargate TLS configuration and connectivity |

## 8. Verification Strategy

| Requirement ID | Verification Method |
|----------------|---------------------|
| REQ-MUN-001–021 | HTTP and persistence integration tests |
| REQ-MUN-002–014 | Code boundaries at every valid length from 6 through 10, rejection below 6 and above 10, normalization, character-set and duplicate-name tests, including acceptance at 150 characters and rejection at 151 |
| REQ-MUN-015 | UUID generation and immutability tests |
| REQ-MUN-022–025 | HTTP tests for `400`, `404`, `409` and `500` |
| REQ-MUN-026–028 | Centralized RFC 9457 and non-disclosure tests |
| REQ-MUN-029–036 | Missing, invalid, insufficient and valid JWT tests |
| REQ-MUN-037 | Deny-by-default security test across protected operations |
| REQ-MUN-038 | Deployment HTTPS configuration and production connectivity verification |
| REQ-MUN-039 | `ADMIN` create/retrieve and `READER` retrieve/create-denial tests |
| AC-MUN-005 | PostgreSQL concurrent duplicate-code test proving exactly one success |
| CR-MUN-002 migration | PostgreSQL Testcontainers verification of V1, insertion of existing valid data, application of V2 and preservation of existing rows |
| CR-MUN-002 mixed versions | Documented inferred compatibility matrix in T11; runtime verification of old/new application and V1/V2 schema combinations deferred to T10 |
| CR-MUN-002 rollback | Explicitly documented rollback limitations and data-preserving forward-fix recovery procedure |

Apply Red-Green-Refactor to each behavior:

1. Add the smallest failing behavior test.
2. Implement the minimum change needed to pass.
3. Refactor without changing observable behavior.
4. Re-run the focused and relevant integration suites.

## 9. Implementation Sequence

1. Verify the Java 21 toolchain and Maven build.
2. Prepare required dependencies and PostgreSQL Testcontainers configuration.
3. Prepare the Flyway migration and normalized database constraints.
4. Apply Red-Green-Refactor to domain validation and normalization.
5. Apply Red-Green-Refactor to persistence and retrieval.
6. Apply Red-Green-Refactor to REST creation and response contracts.
7. Add centralized RFC 9457 handling and verify error behavior.
8. Configure stateless JWT authentication and deny-by-default authorization.
9. Verify role behavior, duplicate-code concurrency and the approved HTTP contracts.
10. Verify production HTTPS after deployment configuration exists.
11. For CR-MUN-002, implement and verify the code evolution only through T11 after T09 acceptance criteria are updated.

## 10. Pending Decisions

- JWT issuer, JWKS endpoint and authority claim mapping.
- ECS Fargate HTTPS configuration and verification.

Resolved project conventions:
- Datasource environment properties: `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.
- Municipality error codes: approved status-to-code mappings are recorded in [the municipality specification](municipalities-draft.md).

## 11. Approval

- Status: Approved
- Approved by: User
- Approval date: 2026-12-06
