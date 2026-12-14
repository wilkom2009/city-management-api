# City Management API — AI Engineering Starter Kit

## Overview

An experimental Java REST API designed to explore **AI-Augmented Software Engineering** through a structured, governance-driven development approach.

Beyond implementing business functionality, this project demonstrates how AI coding assistants can be integrated into the software engineering lifecycle while preserving architectural consistency, code quality, security, traceability, and human oversight.

This branch represents the custom Starter Kit experiment, preceding the adoption of GitHub Spec Kit.

## Engineering Objectives

- Context Engineering and persistent agent instructions.
- Spec-Driven Development (SDD).
- AI-assisted technical planning and task decomposition.
- AI-assisted coding, testing, and code review.
- Controlled specification evolution and impact analysis.
- Human-in-the-loop governance.
- AI evaluation, productivity, and cost analysis.

## Technical Stack

| Component           | Technology                                                 |
| ------------------- | ---------------------------------------------------------- |
| Language            | Java 21                                                    |
| Framework           | Spring Boot 4.2.0                                          |
| Build               | Maven Wrapper                                              |
| Database            | PostgreSQL                                                 |
| Persistence         | Spring Data JPA                                            |
| Database migrations | Flyway                                                     |
| Testing             | JUnit, Mockito, MockMvc, Testcontainers                    |
| Architecture        | Modular Monolith, Package by Feature, Layered Architecture |
| AI assistants       | GitHub Copilot, ChatGPT                                    |
| Target security     | OAuth2 Resource Server, JWT                                |
| Target deployment   | AWS ECS Fargate                                            |

## AI Engineering Starter Kit

The project introduces a lightweight, repository-driven framework for guiding AI assistants through engineering activities.

```text
.
├── AGENTS.md
├── .ai/
│   ├── workflows/
│   └── templates/
├── .amazonq/
│   └── rules/
├── .github/
│   └── copilot-instructions.md
├── docs/
│   ├── ARCHITECTURE.md
│   ├── ENGINEERING-STANDARDS.md
│   ├── BUSINESS-RULES.md
│   ├── adr/
│   └── specs/
├── src/
└── pom.xml
```

### Engineering Workflows

| Workflow                | Purpose                                              |
| ----------------------- | ---------------------------------------------------- |
| Technical Planning      | Translate requirements into technical designs        |
| Task Decomposition      | Produce ordered and verifiable implementation tasks  |
| Specification Evolution | Manage requirement changes and impact analysis       |
| SDD Lifecycle           | Coordinate development stages and approval gates     |
| Task Execution          | Guide controlled AI-assisted implementation          |
| Test Verification       | Assess test quality, coverage and reliability        |
| Code Review             | Identify, classify and validate engineering findings |

Reusable templates support technical planning, task decomposition, impact analysis and AI evaluation.

## Development Lifecycle

The engineering process follows a structured sequence:

```mermaid
flowchart TD
    A[Functional Specification] --> B[Technical Planning]
    B --> C[Task Decomposition]
    C --> D[Human Approval]
    D --> E[AI-assisted Implementation]
    E --> F[Testing and Verification]
    F --> G[Code Review]
    G --> H[Human Validation]
    H --> I[Controlled Evolution]
    I --> A
```

Human approval remains central to architectural decisions, scope changes, sensitive operations, and implementation readiness.

## Functional Scope

| Capability                                   | Status                |
| -------------------------------------------- | --------------------- |
| Municipality creation                        | Implemented           |
| Municipality retrieval by UUID               | Implemented           |
| Domain validation and normalization          | Implemented           |
| Database uniqueness and concurrency handling | Implemented           |
| Centralized RFC 9457 error handling          | Implemented           |
| Database schema evolution                    | Implemented           |
| Municipality retrieval by code               | Specified and planned |
| JWT authentication and role authorization    | Pending               |
| Cloud deployment                             | Planned               |

## Getting Started

### Prerequisites

- Java 21
- Docker
- Git

The project includes the Maven Wrapper. A separate Maven installation is not required.

### Run automated tests

```bash
./mvnw clean test
```

PostgreSQL integration tests use Testcontainers and require a running Docker environment.

### Run the application

Configure a PostgreSQL database and provide the following environment variables:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

Start the application:

```bash
./mvnw spring-boot:run
```

## Experimental Results

| Indicator                     | Result |
| ----------------------------- | -----: |
| Automated tests passed        |  86/86 |
| Test failures                 |      0 |
| Test errors                   |      0 |
| Skipped tests                 |      0 |
| Engineering workflows         |      7 |
| Reusable templates            |      4 |
| Architecture Decision Records |      3 |
| Controlled change requests    |      2 |

The experiment also evaluated context optimization, targeted mutation testing, AI-assisted code review, session recovery, security guardrails, and token and credit consumption.

These results represent project-specific observations rather than generalized productivity benchmarks.

## Key Lessons Learned

- Persistent context improves continuity across AI sessions.
- Specifications and acceptance criteria reduce implementation ambiguity.
- Explicit dependencies and approval gates improve execution control.
- AI-generated tests and reviews require independent verification.
- Lower token consumption does not necessarily mean higher engineering quality.
- Prompt-based guardrails complement, but do not replace, technical security controls.
- Maintaining a custom AI engineering framework introduces additional maintenance overhead.

## Limitations and Next Steps

This branch is preserved as an educational and comparative engineering experiment.

The Starter Kit is not intended to compete with established frameworks or to provide a production-ready AI development platform.

Subsequent experiments focus on adopting GitHub Spec Kit, applying the engineering principles learned here, and evaluating standard framework capabilities before introducing advanced customizations.

The repository history was reconstructed from preserved source files following the loss of the original local Git metadata. Functional restoration was verified through the automated test suite.
