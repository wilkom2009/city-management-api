# ADR 002: Database Strategy

**Status:** Accepted

## Context

The API needs a reliable relational database for structured city-management data, consistent local development, reproducible schema changes, and tests that do not depend on uncontrolled external services. Amazon RDS will be the production database target.

## Options considered

- PostgreSQL with Spring Data JPA and Flyway.
- MySQL or another relational database with the same Spring/JVM stack.
- Direct JDBC or jOOQ without an ORM abstraction.
- Manual or application-managed schema creation instead of migrations.

## Decision

PostgreSQL is the standard database. Spring Data JPA is used for persistence, Flyway manages schema migrations, Docker Compose provides local database infrastructure, Testcontainers provides isolated integration tests, and Amazon RDS is the production target.

## Rationale

- PostgreSQL offers mature relational features and good operational support on AWS.
- Spring Data JPA integrates directly with Spring Boot and reduces persistence boilerplate.
- Flyway makes database changes versioned and reproducible.
- Docker Compose and Testcontainers keep local and test environments close to the production database.
- Amazon RDS avoids operating PostgreSQL as a self-managed database service.

## Consequences

- PostgreSQL-specific behavior must not leak into application code unnecessarily.
- Schema changes require reviewed Flyway migrations.
- Integration tests require a container runtime when Testcontainers is used.
- Local and test data sources require explicit, environment-specific configuration.
