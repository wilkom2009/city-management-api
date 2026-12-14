# Code Review Workflow

## Objective

Perform independent, evidence-based code reviews
and verify compliance with approved requirements,
architecture and engineering standards.

## Required Context

- Review scope and relevant code changes.
- Approved requirements and acceptance criteria.
- Architecture and ADRs.
- Engineering standards.
- Relevant implementation and tests.

## Review Strategy

- Start with a broad review to identify risk areas.
- Perform focused reviews on relevant high-risk areas.
- Prefer independent sessions for implementation,
  review and final verification.
- Consolidate and deduplicate findings.

## Review Dimensions

- Functional correctness.
- Architectural compliance.
- Security and error handling.
- Transactions, concurrency and reliability.
- Performance and resource management.
- Maintainability and duplication.
- Test quality and requirement coverage.

## Finding Format

Each finding must include:

- Unique ID.
- Severity: Critical, High, Medium, Low or Informational.
- Classification: Confirmed or Potential Risk.
- File and line references.
- Technical evidence.
- Concrete impact or failure scenario.
- Minimal recommended correction.

## Human Triage

- Validate findings against actual evidence.
- Identify false positives and optional improvements.
- Reassess severity when necessary.
- Approve, defer or reject proposed corrections.
- Require explicit approval before remediation.

## Remediation

- Correct approved findings only.
- Preserve existing behavior and user changes.
- Add regression tests when applicable.
- Avoid unrelated refactoring.
- Do not introduce new contract decisions without approval.
- Report newly discovered gaps requiring human decisions.

## Independent Verification

- Verify each approved finding against the corrected code.
- Confirm regression test effectiveness.
- Run relevant tests and report actual results.
- Detect regressions introduced by corrections.
- Classify findings as Resolved, Unresolved or Partially Resolved.

## Completion Gate

- All approved blocking findings are resolved.
- Verification evidence is available.
- Deferred findings are explicitly documented.
- Final acceptance remains a human decision.

## Constraints

- Default to read-only review.
- Do not invent defects or requirements.
- Distinguish evidence from assumptions.
- Do not claim verification without evidence.
- Do not commit or push without authorization.
