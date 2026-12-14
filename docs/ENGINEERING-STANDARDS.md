# Engineering Standards

## Established Standards

### Design

- Apply the SOLID principles to classes, interfaces, and dependencies.
- Apply Clean Code principles: explicitly name classes, methods, and variables; keep units small and focused.
- Limit comments to information that the code cannot express clearly.
- Remove dead code, unused branches, unused dependencies, and abstractions without a current need.
- Use constructor injection to provide required dependencies.
- Keep DTOs used at HTTP boundaries separate from domain or persistence entities.
- Do not place business logic in controllers.

### Test-Driven Development

- Apply TDD to new behavior and defect corrections:
  1. Red: write the test and verify that it fails.
  2. Green: implement the minimum necessary change and verify that it passes.
  3. Refactor: improve the code while keeping the tests green.
- Name tests according to the behavior they verify.
- Add a non-regression test to every defect correction.
- Keep tests deterministic, independent of execution order, and isolated from uncontrolled external dependencies.
- Verify business rules and observable contracts instead of implementation details.

### Security

- Apply Secure by Design from the start of the design process.
- Use OWASP as a reference for inputs, outputs, data access, and errors.
- Validate data at the application's exposed boundaries.
- Never commit a secret or sensitive data.
- Externalize environment-specific values and sensitive configuration.
- Return non-disclosing errors to clients; keep technical details in protected logs.
- Verify authorization for protected operations when they are implemented.

### API Errors

**Status: Established.**

- All REST APIs MUST use RFC 9457 Problem Details.
- Every API error response MUST include a stable `errorCode`.
- REST exception handling MUST be centralized.
- Error responses MUST not expose sensitive technical details.

### Target Security Architecture

**Status: Accepted target.**

- The project MUST use Spring Security.
- Protected APIs MUST use OAuth 2.0 Resource Server authentication with JWT bearer tokens.
- HTTP sessions MUST be stateless.
- Access MUST be denied by default.
- Production traffic MUST use HTTPS.
- Authorization behavior MUST be covered by tests.
- The identity provider and its configuration remain a deferred decision.

This target security architecture does not select an identity provider or establish an internal user-management model.

### Municipality Feature Standards

**Status: Established for this feature.**

The approved [Municipality specification](specs/municipalities-draft.md) establishes these feature-specific requirements. Project-wide standards apply unchanged.

- The `ADMIN` authority may create and retrieve municipalities.
- The `READER` authority may retrieve municipalities but may not create them.
- Test missing, invalid and insufficient-authorization cases.
- Test `ADMIN` create and retrieve behavior and `READER` retrieve behavior.
- Test concurrent duplicate municipality-code creation.
- Use `400` for invalid input and malformed UUIDs, `404` for unknown municipalities, `409` for duplicate codes, and `500` for unexpected failures.
- Apply TDD to every municipality behavior and defect correction.

## Code Generation and Reuse

- Prefer reuse over new implementation when appropriate.
- Follow established architecture and naming conventions.
- Avoid duplicate functional behavior.
- Introduce abstractions only for demonstrated needs.
- Generate only necessary classes and methods.
- Preserve existing behavior outside the task scope.
- Do not introduce unapproved architectural patterns.
- Prefer small, cohesive and verifiable changes.

## Java Naming Conventions

- Domain model: `<Feature>`
- JPA entity: `<Feature>Entity`
- Repository: `<Feature>Repository`
- Application service: `<Feature>Service`
- REST controller: `<Feature>Controller`
- HTTP request: `<Action><Feature>Request`
- HTTP response: `<Feature>Response`
- Application command: `<Action><Feature>Command`
- Configuration: `<Responsibility>Configuration`
- Unit test: `<ClassUnderTest>Test`
- Persistence test: `<Feature>PersistenceTest`

Avoid generic Utils, Helper, Manager and Impl suffixes
unless explicitly justified.

## Lombok Usage

- Prefer `@Getter` for JPA entities.
- Prefer `@RequiredArgsConstructor` for dependency injection.
- Use `@NoArgsConstructor(access = AccessLevel.PROTECTED)`
  for JPA entities when appropriate.
- Use `@Slf4j` when logging is required.
- Use `@Builder` only when justified.
- Avoid `@Data` on JPA entities.
- Avoid unrestricted class-level setters.
- Keep constructors explicit when enforcing business invariants.

## Java Records

- Prefer records for immutable requests and responses.
- Use records for commands and value objects when appropriate.
- Do not use records as JPA entities.
- Preserve explicit domain behavior and identity semantics.

## Test Effectiveness

- Derive tests from approved requirements and acceptance criteria.
- Verify observable behavior, not implementation details.
- Cover positive, negative and boundary scenarios.
- Use precise assertions that verify the expected behavior.
- Do not consider code coverage sufficient evidence of correctness.

## Test Integrity

- Never weaken assertions to make tests pass.
- Never disable or skip failing tests without explicit approval.
- Do not change expected results without requirement evidence.
- Do not mock the behavior being verified.
- Report actual passed, failed and skipped tests.

## Test Determinism

- Ensure test independence and data isolation.
- Control time, locale and external dependencies when relevant.
- Synchronize concurrent test execution.
- Use bounded waits and guarantee resource cleanup.
- Verify database constraints against the actual database engine.

## Framework and Configuration

- Prefer framework auto-configuration over custom configuration.
- Justify manual configuration before introducing it.
- Reuse compatible test infrastructure and configuration.
- Avoid duplicating business validation across layers.
- Use locale-independent normalization for technical identifiers.

## Proposed Standards

**Status: Proposed.**

The following choices are not validated:

- Select the formatting, linting, and static analysis tools.
- Define coverage thresholds and blocking quality metrics.
- Define package and REST resource naming conventions.
- Define pagination and OpenAPI documentation conventions.
- Define mandatory test categories for each feature.
- Define detailed build and CI/CD workflow rules.

A proposed decision becomes an established standard only after explicit validation and documentation.
