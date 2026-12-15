# City Management API Constitution

## Core Principles

### I. Modular Monolith and Feature-Owned Boundaries

The system MUST remain a modular monolith. Production code MUST be organized by feature,
and each feature MUST follow layered responsibilities appropriate to its domain, application,
and infrastructure concerns. Dependencies MUST point toward the feature's domain and avoid
cross-feature coupling except through explicit public interfaces. API components MUST be
organized into controller, request, and response packages. Application components MUST be
organized into service, command, result, and exception packages. Domain models and domain
exceptions MUST remain separate. Feature persistence components MUST reside under
`infrastructure.persistence`. Shared API error handling MUST reside under the application-level
`infrastructure.api.error` package, while feature-specific business exceptions MUST remain
within their owning feature and layer. Tests MUST mirror production package organization.
Packages MUST represent implemented responsibilities; empty packages MUST NOT be created.

### II. SOLID, KISS, and YAGNI

Design and implementation MUST apply SOLID principles and the simplest solution that satisfies
approved requirements. Code MUST NOT add abstractions, configuration, extensibility, or
features that are not justified by current evidence or an approved specification.

### III. Test-Driven Development (NON-NEGOTIABLE)

Behavior changes MUST follow Red-Green-Refactor: add or update a focused test, demonstrate that
it fails for the intended reason, implement the smallest change that passes, and refactor while
preserving passing tests. Tests MUST cover the externally observable behavior and meaningful
edge cases affected by the change.

### IV. Security by Design

Threat modeling and security controls MUST be considered when designing features and handling
data. Implementation MUST follow OWASP principles, including least privilege, input and output
validation, secure authentication and authorization, safe error handling, and protection against
injection, sensitive-data exposure, and insecure dependencies.

### V. Database Integrity and Versioned Migrations

Database constraints and application invariants MUST preserve referential and transactional
integrity. Schema changes MUST use reviewable, versioned migrations that are forward-applicable
and compatible with the project's approved migration and rollback strategy.

### VI. Human Approval for Significant Decisions

Architectural, security-sensitive, data-model, dependency, migration, public-contract, or
other significantly irreversible decisions MUST receive explicit human approval before
implementation. Routine implementation choices MAY proceed without approval when they remain
within the approved specification and this constitution.

### VII. Evidence-Based Completion

A change MUST NOT be reported as complete without reproducible verification evidence. Verification
MUST cover relevant tests and checks for the changed behavior, with failures or limitations
reported explicitly rather than inferred away.

## Additional Constraints

The project MUST avoid unapproved technology choices and MUST NOT invent business requirements.
Approved specifications and technical plans are authoritative within their scopes. Secrets MUST
NOT be committed or exposed, and the constitution MUST remain concise enough for developers and
reviewers to apply consistently.

## Development Workflow

Feature work MUST begin with an approved specification and, when needed, an approved technical
plan. Implementation MUST use the existing project workflow and follow Test-Driven Development.
Changes MUST preserve existing behavior unless the approved specification authorizes a change.
The final state MUST be verified with the project's prescribed build and test tools before
completion is claimed.

## Governance

This constitution supersedes informal practice and is the governing engineering policy for the
project. Amendments MUST document the reason for the change, identify affected principles or
sections, receive human approval, and update the constitution version and amendment date.
Reviews MUST check applicable principles and report non-compliance with a concrete remediation
plan.

The constitution uses semantic versioning: MAJOR removes or redefines governance or principles,
MINOR adds or materially expands a principle or section, and PATCH makes clarification or
wording-only refinements.

**Version**: 1.1.0 | **Ratified**: 2026-12-15 | **Last Amended**: 2026-12-15
