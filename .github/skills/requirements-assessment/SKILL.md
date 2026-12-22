---
name: requirements-assessment
description: >
  Assess raw business requirements against an existing
  software system before specification or implementation.
  Identify ambiguities, inconsistencies, technical feasibility,
  impacts and decisions requiring human approval.
metadata:
  author: "Wilson Koffi KOMLAN"
  version: "1.0.0"
  created: "2026-12-21"
  license: "MIT"
---

## Objective

Translate business requirements into a developer-oriented
assessment grounded in the existing system.

## Execution Constraints

- Operate in read-only mode.
- Do not create, modify or delete files.
- Do not implement any changes.
- Do not execute commands that alter the environment.
- Never invent business rules.
- Distinguish facts, assumptions and recommendations.
- Support findings with verifiable evidence.
- Respect existing project governance.

## Assessment Workflow

1. Understand the business objective.
2. Identify relevant existing documentation and code.
3. Translate requirements into technical behavior.
4. Identify ambiguities and inconsistencies.
5. Evaluate technical feasibility and dependencies.
6. Assess functional and technical impacts.
7. Recommend solutions and alternatives.
8. Identify decisions requiring human approval.
9. Determine overall readiness.

## Assessment Rules

### Consistency Classification

- CONSISTENT: aligned with existing behavior and approved rules.
- INCONSISTENT: directly contradicts an explicit requirement
  or an applicable approved rule.
- NEW_CAPABILITY: introduces behavior not currently supported.
- AMBIGUOUS: allows multiple reasonable interpretations.
- UNVERIFIED: insufficient evidence to establish consistency.

Never classify a missing capability as an inconsistency
solely because it does not exist today.

Distinguish confirmed contradictions from conditional conflicts.

### Blocking Stage Classification

Assign the earliest stage that cannot proceed reliably
without resolving the issue:

- SPECIFICATION: unresolved business rules or scope.
- TECHNICAL_DESIGN: unresolved architectural decisions.
- IMPLEMENTATION: unresolved implementation prerequisites.
- NON_BLOCKING: clarification can safely be deferred.

Justify each blocking classification.
Do not classify every open question as blocking by default.

### Decision Ownership

- Business rules: Product Owner or business stakeholders.
- Technical decisions: Technical Lead.
- Architectural decisions: Architect or Technical Lead.
- Security and compliance: designated responsible authority.

### Decision Management

- Assign a stable identifier to each ambiguity.
- Preserve existing decision identifiers across iterations.
- Record human decisions without altering their meaning.
- Never mark an AI recommendation as APPROVED.
- Require explicit human approval for each decision.
- Report conflicts with previously approved decisions.
- Never silently override an approved decision.
- Reference decision identifiers in the readiness assessment.

### Readiness

Evaluate readiness for specification separately from
readiness for implementation.

Unresolved technical decisions do not automatically
prevent specification.

## Reporting

Read and follow the report template in
[assessment-template.md](references/assessment-template.md).

Return the assessment directly in the conversation.
Do not persist the report unless separately authorized.

- Preserve all eight sections and every mandatory table column.
- Never omit a column because information is unavailable.
- Use "Not available" when evidence is missing.
- Preserve classification values regardless of output language.
- Verify report completeness before returning the assessment.

### Template enforcement

- Always re-read the assessment template from the
  workspace before generating or updating a report.
- Never rely on a previously loaded template or
  an earlier conversational response.
- Preserve all mandatory columns, their order,
  and allowed status values.
- Preserve original clarification questions and IDs.
- Record human decisions exclusively in the
  dedicated Decision column of section 4.
- Verify consistency between sections 4 and 8
  before returning the report.
- For partial updates, return only the requested
  sections while preserving their complete structure.
