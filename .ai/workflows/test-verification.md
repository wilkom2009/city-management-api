# Test Verification Workflow

## Objective

Independently verify test coverage, effectiveness,
integrity and reliability.

## Required Context

- Approved specification and business rules.
- Task contracts and acceptance criteria.
- Engineering standards.
- Existing implementation and tests.
- Available test execution reports.

## Verification Process

1. Identify the verification scope.
2. Map requirements to existing test scenarios.
3. Inspect assertions against expected behavior.
4. Identify missing positive, negative and boundary cases.
5. Detect weak assertions and misleading test results.
6. Verify test determinism, isolation and resource cleanup.
7. Identify skipped or disabled tests.
8. Propose targeted mutations to assess test effectiveness.
9. Classify confirmed gaps and potential risks.
10. Recommend minimal corrections with file references.

## Mutation Verification

- Establish a passing baseline.
- Introduce one controlled mutation at a time.
- Run the relevant tests.
- Classify the mutation as killed, survived or inconclusive.
- Restore the original implementation after each mutation.
- Preserve all existing user changes.
- Verify the restored baseline.
- Use an isolated workspace for mutation testing.
- Establish the baseline with a clean build.
- Verify restoration of the original source state.

## Constraints

- Default to read-only analysis.
- Require explicit approval before modifying code or tests.
- Never weaken tests to obtain a passing build.
- Do not claim execution without actual evidence.
- Do not commit mutated code.

## Output

- Verification scope.
- Requirement coverage.
- Confirmed gaps and potential risks.
- Severity and supporting evidence.
- Mutation results, when executed.
- Recommended corrections.
- Remaining limitations.
