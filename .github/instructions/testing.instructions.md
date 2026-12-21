---
applyTo: "**/src/test/java/**/*.java"
---

# Java Testing Instructions

- Use JUnit Jupiter for automated tests.
- Use Testcontainers with PostgreSQL for database integration tests.
- Test observable behavior rather than implementation details.
- Keep tests independent and reproducible.
- Use descriptive test method names.
- Follow the Arrange-Act-Assert pattern where appropriate.
- Preserve existing regression tests when introducing new features.