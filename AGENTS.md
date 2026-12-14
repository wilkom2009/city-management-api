# Project Context

City Management API is a Java REST API for managing
municipalities.

## Technical Context

- Java 21
- Spring Boot
- Maven Wrapper
- GitHub Spec Kit for Spec-Driven Development

## Engineering Governance

- Follow the project constitution located at
  `.specify/memory/constitution.md`.
- Treat approved specifications and technical plans
  as authoritative within their respective scopes.
- Report conflicting instructions instead of
  silently resolving them.

## Development Workflow

Use GitHub Spec Kit for feature development.

- Use `speckit-specify` for functional requirements.
- Use `speckit-clarify` for unresolved requirements.
- Use `speckit-plan` for technical planning.
- Use `speckit-tasks` for task decomposition.
- Use `speckit-analyze` for consistency analysis.
- Use `speckit-implement` for approved implementation.

Do not bypass required prerequisites or approval gates.

## Verification

- Use the Maven Wrapper.
- Run `./mvnw clean test` for full test verification.
- Report actual verification results.

## Agent Behavior

- Ask for clarification when requirements are ambiguous.
- Preserve approved decisions and existing functionality.
- Do not expose secrets or sensitive information.
- Do not commit or push without explicit authorization.
- Do not claim completion without verification.
