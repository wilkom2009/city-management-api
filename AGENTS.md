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
- Expose setters only for explicitly supported state changes that preserve domain invariants.
- Clean classes : delete unused import
- Prefer explicit imports over fully qualified class names in code, except when resolving naming conflicts.
- Remove unused imports from all modified Java files before completing a task.
- Validate nullable inputs before dereferencing them.
- Use explicit guard clauses to establish non-null preconditions and fail fast when required values are missing.
- Do not rely on implicit null checks performed by unrelated method calls.
- Prefer instanceof pattern matching over unchecked type casts when the runtime type is uncertain.
- Avoid redundant null checks when non-null guarantees are already established by explicit contracts.
- Review modified Java code for potential null dereferences and unsafe casts before completing a task.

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
- Create the listed subpackages only when they contain corresponding implementation classes.
- Do not create empty packages.

## Engineering Governance

- Follow `.specify/memory/constitution.md` for project-wide engineering constraints.
- Approved business decisions define functional intent.
- Approved specifications define expected behavior.
- Approved technical plans define implementation design.
- Skills define task-specific execution procedures.
- Report material conflicts and request human resolution before proceeding with affected work.
- If the constitution is unavailable, report the issue and stop work that depends on it.

### Conflict Resolution

- Apply each authoritative source within its defined scope.
- Project-wide engineering constraints apply to all features.
- Feature-specific decisions may extend previously approved
  behavior when explicitly authorized.
- Technical plans must comply with approved requirements.
- Skills must respect project governance and approval gates.
- If a material conflict remains unresolved, stop the
  affected work and request human clarification.

## Business Decision Traceability

- Feature-specific decisions are stored in `docs/decisions/<feature-id>-<feature-name>.md`.
- Read the current feature's decision log when present.
- Consult other decision logs only for shared behavior, dependencies or compatibility constraints.
- If no decision log exists, use available approved requirements as the source of functional intent.
- Preserve decision identifiers across Spec Kit artifacts.
- Distinguish approved, deferred and open decisions.
- Never treat deferred decisions as approved solutions.
- Do not modify approved decisions without explicit human authorization.

## Development Workflow

Use GitHub Spec Kit for feature development.

- Use `speckit-specify` for functional requirements.
- Use `speckit-clarify` for unresolved requirements.
- Use `speckit-plan` for technical planning.
- Use `speckit-tasks` for task decomposition.
- Use `speckit-analyze` for consistency analysis.
- Never bypass required prerequisites or approval gates.
- If a mandatory prerequisite is missing, report it and stop the affected workflow stage.

Do not bypass required prerequisites or approval gates.

## Verification

- Use the Maven Wrapper.
- Run `./mvnw clean test` for full test verification.
- Report actual verification results.
- If verification fails or cannot run, report the failure, known cause and remaining verification gaps.
- Never claim successful verification without evidence.

## Agent Behavior

- When ambiguity affects scope, business behavior, security or data integrity, stop the affected work and request human clarification.
- Report non-blocking ambiguities and continue only with independently approved work.
- Never invent missing business requirements.
- Preserve approved decisions and existing functionality.
- Do not expose secrets or sensitive information.
- Do not commit or push without explicit authorization.
- Do not claim completion without verification.
- Resolve all project paths relative to the Git repository root.
- Never create, modify or delete files outside the repository without explicit human authorization.
- Before modifying files, verify the repository root using `git rev-parse --show-toplevel`.
- If the repository root cannot be determined or differs from the intended project, stop and report the mismatch.
