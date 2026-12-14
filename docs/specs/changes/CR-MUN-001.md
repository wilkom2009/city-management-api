# Impact Analysis — Municipality Name Length 100 to 150

## Metadata

- Change ID: CR-MUN-001
- Status: Approved; execution complete
- Source specification: [Municipality specification](../municipalities-draft.md)
- Related technical plan: [Municipality implementation plan](../municipalities-plan.md)
- Related task decomposition: [Municipality tasks](../municipalities-tasks.md)

## 1. Change Request

- Current requirement: Municipality names contain 2 to 100 characters after surrounding whitespace is trimmed.
- Requested requirement: Municipality names contain 2 to 150 characters after surrounding whitespace is trimmed.
- Business justification: Not provided.

## 2. Requirement Delta

| Requirement ID | Before | After |
| -------------- | ------ | ----- |
| REQ-MUN-009 | 2 to 100 characters after trimming | 2 to 150 characters after trimming |
| AC-MUN-006 | Reject names longer than 100 characters | Reject names longer than 150 characters |

## 3. Impacted Artifacts

| Artifact | Impact | Evidence | Required change |
| -------- | ------ | -------- | --------------- |
| [Municipality specification](../municipalities-draft.md) | Defines the authoritative name boundary and its acceptance criterion | REQ-MUN-009 and AC-MUN-006 specified 100 characters | Raise maximum to 150; retain minimum, trimming and character rules |
| [Business rules](../../BUSINESS-RULES.md) | BR-MUN-002 repeats the approved name boundary | BR-MUN-002 specified 2 to 100 characters | Raise maximum to 150 |
| [Technical plan](../municipalities-plan.md) | Defines data constraints and verification | Plan maps REQ-MUN-009 to validation/persistence; Unicode counting remains an identified assumption | Specify consistent 2-to-150 boundaries and 150/151 boundary verification |
| [Task decomposition](../municipalities-tasks.md) | T03, T04, T06 and T09 cover persistence, domain, HTTP and end-to-end checks | All four tasks are Pending; T03 and T04 described name length as a planned constraint | Update only relevant acceptance criteria and scope; preserve statuses and identifiers |

## 4. Implementation and Test Impact

| Component | Current state | Required change |
| --------- | ------------- | --------------- |
| Municipality domain validation | Not implemented | Enforce 2–150 after trimming; accept 150 and reject 151 |
| PostgreSQL schema and persistence mapping | Not implemented | Apply a 150-character maximum consistently and verify persistence boundaries |
| HTTP contract validation | Not implemented | Accept a valid 150-character name; return `400` for 151 |
| Municipality feature tests | Not implemented; only application context loading currently exists | Add planned domain, persistence, HTTP and end-to-end boundary tests under T03/T04/T06/T09 |

No application code was changed. If a 100-character schema is deployed before implementation, widen it through a reviewed Flyway migration without truncating existing data.

## 5. Task Impact

| Task ID | Current status | Impact | Required action |
| ------- | -------------- | ------ | --------------- |
| T03 | Pending | Database constraints and persistence boundary coverage must reflect 150 | Explicitly require 150 acceptance and 151 rejection in persistence verification |
| T04 | Pending | Domain name validation maximum changes | Update scope and acceptance criteria to 2–150 and test 150/151 |
| T06 | Pending | HTTP input validation must expose the updated boundary | Verify valid 150-character input and `400` for 151 |
| T09 | Pending | Full feature verification must include the updated limit | Add end-to-end 150/151 acceptance criteria |

All task identifiers, dependencies and execution states are preserved.

## 6. Unaffected Artifacts

| Artifact | Reason to preserve |
| -------- | ------------------ |
| Other municipality requirements and acceptance criteria | Code rules, identifiers, API operations, authorization, errors, trimming, permitted characters, case and duplicate-name behavior are unchanged |
| [ADR 001](../../adr/001-application-architecture.md), [ADR 002](../../adr/002-database-strategy.md) and [ADR 003](../../adr/003-cloud-deployment-strategy.md) | No architecture, database technology or deployment decision changes |
| Other task definitions and execution records | No impact from the name maximum change |
| Application code and build configuration | User authorized documentation/task updates only and prohibited application implementation |

## 7. Risks and Blockers

| Risk or blocker | Impact | Proposed resolution |
| --------------- | ------ | ------------------- |
| Unicode character-count semantics may differ between application and PostgreSQL | Boundary behavior could vary for some Unicode input | Preserve consistent semantics across layers and verify approved Unicode boundaries before implementation |
| Existing consumers may assume names never exceed 100 characters | Longer response values could exceed downstream constraints | Check consumers before rollout if any exist; no municipality API is currently implemented |
| A 100-character database limit could already be deployed by implementation time | The application may reject otherwise valid names | Use a Flyway migration to widen the limit without truncation |
| Business justification was not supplied | Rationale cannot be documented | Record the supplied rationale if one is approved later; this does not block the requested limit update |

## 8. Change Propagation Sequence

1. Update REQ-MUN-009 and AC-MUN-006 in the authoritative specification.
2. Align BR-MUN-002, the technical plan, and the T03/T04/T06/T09 task contracts.
3. Keep all task states, identifiers, dependencies, unrelated requirements and ADRs unchanged.
4. Implement and verify the application boundary only when separately authorized.

## 9. Consistency and Regression Verification

- [x] Updated requirements are consistent.
- [x] Business rules reflect the approved change.
- [x] Technical plan remains aligned.
- [x] T03, T04, T06 and T09 task contracts reflect the new boundary and retain their prior states.
- [x] Relevant tests are planned at 150/151 boundaries; application tests were not run because no code changed.
- [x] Unaffected requirements and ADRs remain unchanged.
- [x] Existing approved decisions are preserved.

## 10. Approval

- Status: Approved
- Approved by: User
- Approval date: 2026-12-06

## 11. Change Execution Record

- Updated artifacts:
  - `docs/specs/municipalities-draft.md`
  - `docs/BUSINESS-RULES.md`
  - `docs/specs/municipalities-plan.md`
  - `docs/specs/municipalities-tasks.md`
  - `docs/specs/changes/CR-MUN-001.md`
- Verification evidence:
  - Reviewed T03, T04, T06 and T09; all remain Pending with identifiers and dependencies unchanged.
  - Updated the specification, business rule, plan and task criteria to use a 150-character maximum.
  - Targeted search found no remaining active 2-to-100 or 100-character maximum rules in the updated specification, business rules, plan or tasks.
  - `git diff --check` passed.
  - Documentation-only change; application tests were not run because no application code changed.
- Unchanged artifacts: ADRs, unrelated requirements and task records, application code and build configuration.
- Remaining work: Implement the approved limit and boundary tests under the existing tasks when application implementation is authorized.
- Blockers: None for the documentation change.
