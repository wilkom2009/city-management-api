# Architecture

## Current Architecture

The project is a Spring Boot application for managing municipalities, districts, and streets.

- The entry point is a standard Spring Boot application.
- The municipality domain, application operations and persistence are implemented.
- Centralized RFC 9457 error handling is implemented for municipality API failures.
- Municipality REST create and retrieve controllers are implemented.
- Municipality security configuration is not implemented yet.

This description reflects the repository state without assuming future implementation.

## Target Architecture

**Status: Accepted.**

The target architecture is a Spring Boot REST API exposing features for municipalities, districts, and streets.

The application is a modular monolith organized by feature, with a layered structure and pragmatic DDD.

The initial responsibilities are:

- HTTP API adapters;
- use cases and application coordination;
- domain logic;
- persistence;
- infrastructure.

The selected technology stack is PostgreSQL, Spring Data JPA, and Flyway. Docker Compose supports local database infrastructure, and Testcontainers provides isolated integration tests with Amazon RDS as the production database target.

Docker containers are built and deployed through GitHub Actions to Amazon ECS Fargate.

Dependencies should remain oriented toward use cases and the domain: HTTP adaptation and infrastructure must not become their primary concern.

## Package Organization

Organize the application by business feature.

Each feature may contain:

- `domain`: domain models, value objects and business rules.
- `application`: use cases and application services.
- `api`: REST controllers, requests and responses.
- `infrastructure.persistence`: JPA entities, repositories and persistence mappings.

Application-wide technical concerns, including shared HTTP error handling, belong to the root `infrastructure` package.

## Package Granularity

- Adopt Package by Feature + Layer + Subpackages.
- Organize packages by business feature first.
- Separate architectural responsibilities within each feature.
- Introduce cohesive subpackages to improve discoverability
  and maintainability.
- Separate requests, responses, commands, results and
  exceptions when appropriate.
- Keep exceptions within their owning architectural layer.
- Preserve module encapsulation and dependency boundaries.
- Avoid excessive package fragmentation.
- Create packages only for existing responsibilities.
- Apply consistent package conventions across features.
- Mirror production package organization in tests.

## Layer Responsibilities

- Keep domain models independent of Spring, JPA and HTTP.
- Centralize business validation and normalization in the domain.
- Application services coordinate business operations.
- Persistence components handle data storage and retrieval.
- API components handle HTTP contracts and transport mapping.
- Prevent business logic duplication across layers.
- Introduce ports, adapters and additional abstractions only when justified.
- Create packages only when needed.

## Pending Proposals

- Define the exact boundaries of the business modules.
- Define environment profiles and sensitive configuration management.
- Define project-wide pagination and API documentation conventions.
- Define observability: health, metrics, logs, and tracing.

These items remain proposals and must not be treated as established decisions.

## Structural Decisions

Architecture decisions with lasting impact must be recorded under `docs/adr/`.

An ADR must specify:

- the context;
- the options studied;
- the decision;
- the consequences;
- the rejected alternatives.

Accepted decisions are recorded in:

- [ADR 001: Application Architecture](adr/001-application-architecture.md);
- [ADR 002: Database Strategy](adr/002-database-strategy.md);
- [ADR 003: Cloud Deployment Strategy](adr/003-cloud-deployment-strategy.md).

Items under **Pending Proposals** remain subject to validation and documentation.

## Municipality Feature Contract

**Status: Approved.**

The municipality feature follows the accepted modular monolith and uses the [Municipality specification](specs/municipalities-draft.md) as its functional authority.

Persistence and security requirements are inherited from the accepted ADRs and [Engineering Standards](ENGINEERING-STANDARDS.md). Municipality authority assignments and identity-provider scope remain defined in the feature specification.

## Municipality Implementation State

**Status: Current state.**

T03 has added the Flyway municipality schema and JPA persistence representation. T04 has added the municipality domain representation. T05 has added the Spring Data repository and application create/retrieve coordination. T06 has added the municipality REST create and retrieve HTTP adapter. T07 has added centralized RFC 9457 error handling under root infrastructure. No municipality security configuration is implemented yet.

The municipality feature separates API controllers, requests, responses, application commands, exceptions, results and services into responsibility-specific subpackages. Shared RFC 9457 handling resides in `infrastructure.api.error`.

The accepted target architecture and the approved municipality specification describe target behavior, not current implementation.
