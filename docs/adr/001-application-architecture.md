# ADR 001: Application Architecture

**Status:** Accepted

## Context

The City Management API is an initial Spring Boot application for a limited but interconnected municipal domain. The architecture should support evolution and clear feature boundaries without introducing the operational or delivery cost of microservices.

## Options considered

- A traditional monolith organized primarily by technical layers.
- A package-by-feature modular monolith with bounded modules.
- Independent microservices for each domain.

## Decision

The application will use a modular monolith with package-by-feature organization, layered architecture, and pragmatic DDD.

Features will remain independently understandable inside the application, while HTTP adapters, use cases, domain logic, persistence, and infrastructure will have explicit responsibilities. Domain modeling will be applied where it improves clarity and testability, without forcing a full DDD tactical design for simple concepts.

## Rationale

- Keeps the system simple to build, test, deploy, and operate.
- Provides clear feature boundaries and dependencies.
- Avoids premature distributed-system complexity.
- Supports future extraction into services only if real scale or ownership needs justify it.

## Consequences

- Developers must keep feature dependencies explicit and avoid cross-feature coupling.
- HTTP concerns stay outside domain logic, and infrastructure remains replaceable.
- The project has one deployable artifact despite its modular internal structure.
- Module boundaries require discipline because they are not enforced as separate processes or deployments.
