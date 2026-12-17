# Project Context

City Management API is a Java REST API for managing
municipalities.

## Technical Context

- Java 21
- Spring Boot
- Maven Wrapper
- GitHub Spec Kit for Spec-Driven Development

## Java Coding Conventions

- Prefer Java records for immutable domain models,
  DTOs, commands and results.
- Enforce domain invariants in record constructors.
- Use Lombok to reduce unnecessary boilerplate.
- Use @RequiredArgsConstructor for constructor injection.
- Use @Slf4j for logging.
- Use @Getter and controlled constructors for JPA entities.
- Do not use @Data on JPA entities.
- Avoid unnecessary setters.
- Clean classes : delete unused import

## Package Organization

- Follow Package by Feature with layered,
  responsibility-oriented subpackages.
- Organize API components into controller,
  request and response packages.
- Organize application components into service,
  command, result and exception packages.
- Keep domain models and domain exceptions separate.
- Keep persistence components under
  infrastructure.persistence within each feature.
- Place shared API error handling under
  infrastructure.api.error at the application root.
- Keep feature-specific business exceptions
  within their owning feature and layer.
- Mirror production package organization in tests.
- Create packages only when required.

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
- Resolve all project paths relative to the Git repository root.
- Never create, modify or delete files outside the repository
  without explicit human authorization.
- Verify the working directory before executing file operations.
