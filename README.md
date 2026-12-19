# City Management API

## Overview

City Management API is a hands-on engineering project exploring
how artificial intelligence can be effectively integrated into
the Software Development Lifecycle (SDLC).

The project uses a Java-based REST API as a practical experimental
environment to evaluate AI-assisted software engineering methodologies,
tools, governance practices, and their impact on software quality
and engineering productivity.

The primary objective is not simply to generate software using AI,
but to establish reliable, reproducible, and human-supervised
engineering practices.

## AI-Augmented Software Engineering Playbook

The main methodological deliverable of this project is the
[AI-Augmented Software Engineering Playbook](https://github.com/wilkom2009/city-management-api/blob/learning/spec-kit-from-scratch/AI-Augmented-Software-Engineering-Playbook.md).

It consolidates practical lessons learned through hands-on experimentation:

- Context Engineering and Advanced Prompting
- Spec-Driven Development
- AI-assisted Software Design and Implementation
- Test-Driven Development and AI-assisted Code Review
- AI Security, Governance and Guardrails
- Human-in-the-loop Decision Making
- AI Evaluation, Productivity and Cost Engineering
- Framework Portability and Continuous Improvement

The methodology is designed to remain independent of any specific
AI assistant, model, or engineering framework.

## Repository Structure

| Branch | Purpose |
| --- | --- |
| `master` | Project overview and base Spring Boot project |
| [`experiment/starter-kit`](https://github.com/wilkom2009/city-management-api/tree/experiment/starter-kit) | Initial experimental AI Engineering Starter Kit |
| [`learning/spec-kit-from-scratch`](https://github.com/wilkom2009/city-management-api/tree/learning/spec-kit-from-scratch) | Reference implementation using GitHub Spec Kit |

The implemented API, technical specifications, automated tests
and verification evidence are available on the learning branch.

## Reference Implementation

The reference implementation includes:

- Municipality registration and retrieval by UUID
- Municipality retrieval by business code
- Paginated municipality listing with sorting and filtering
- JWT-based authentication and role-based authorization
- PostgreSQL persistence and Flyway migrations
- Automated unit, integration and security tests
- Human-executed API acceptance testing

### Technology Stack

| Area | Technology |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot |
| Architecture | Modular Monolith, Package by Feature |
| Database | PostgreSQL |
| Persistence | Spring Data JPA |
| Database migrations | Flyway |
| Security | Spring Security, OAuth2 Resource Server, JWT |
| Testing | JUnit, Testcontainers |
| API contract | OpenAPI |
| AI-assisted development | GitHub Copilot |
| Spec-Driven Development | GitHub Spec Kit |

## Engineering Principles

1. Engineering knowledge belongs to the project, not the AI tool.
2. Humans remain accountable for engineering decisions.
3. Implementation follows approved requirements and architecture.
4. AI-generated code and evidence require independent verification.
5. Security combines behavioral guardrails, technical enforcement
   and human governance.
6. Productivity must be evaluated through quality, human effort
   and total delivery cost.

## Learning Roadmap

| Phase | Specialization | Status |
| --- | --- | --- |
| 01 | AI-Augmented Software Engineering | Completed |
| 02 | AI Enablement Engineering | Planned |
| 03 | Agentic & Applied AI Engineering | Planned |
| 04 | AI Engineering Lead / AI Solutions Architecture | Planned |

## Project Status

This repository is a personal engineering and learning initiative.

It is not intended to represent a production-ready application
or a complete enterprise AI platform.

## Author

Wilson KOMLAN

Software Engineering | Technical Leadership |
Software Architecture | AI-Augmented Engineering