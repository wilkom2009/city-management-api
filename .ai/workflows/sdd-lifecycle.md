# SDD Lifecycle Workflow

## Objective

Coordinate the feature lifecycle using approved
artifacts, specialized workflows and stage gates.

## Required Context

- Feature or business requirement.
- Current repository state.
- Existing specifications, plans and tasks.
- Artifact approval and execution states.
- Relevant change records and blockers.

## Lifecycle Stages

| Stage              | Required input          | Expected output               |
| ------------------ | ----------------------- | ----------------------------- |
| Specification      | Business requirement    | Approved specification        |
| Technical Planning | Approved specification  | Approved technical plan       |
| Task Decomposition | Approved technical plan | Approved task decomposition   |
| Implementation     | Approved tasks          | Verified implementation       |
| Verification       | Implemented feature     | Verified requirement coverage |

## Workflow Composition

- Technical Planning:
  `.ai/workflows/technical-planning.md`

- Task Decomposition:
  `.ai/workflows/task-decomposition.md`

- Specification Evolution:
  `.ai/workflows/specification-evolution.md`

- Task Execution:
  `.ai/workflows/task-execution.md`

## Process

1. Identify the requested feature.
2. Discover existing lifecycle artifacts.
3. Inspect artifact content and approval states.
4. Verify consistency between dependent artifacts.
5. Identify missing or outdated artifacts.
6. Identify the current lifecycle stage.
7. Evaluate the applicable stage gate.
8. Select the next authorized action.
9. Load the relevant specialized workflow.
10. Execute only when explicitly authorized.

## Stage Gates

### Specification to Technical Planning

- Requirements are sufficiently defined.
- Acceptance criteria are established.
- Blocking ambiguities are resolved.
- Specification is explicitly approved.

### Technical Planning to Task Decomposition

- Technical plan is consistent with the specification.
- Approved architecture decisions are preserved.
- Blocking design decisions are resolved.
- Technical plan is explicitly approved.

### Task Decomposition to Implementation

- Task decomposition is approved.
- Requirements coverage is established.
- Task dependencies are consistent.
- The next task is executable.
- Applicable approval requirements are satisfied.

### Implementation to Verification

- Required implementation tasks are completed.
- Verification evidence is recorded.
- No mandatory acceptance criterion is blocked.

## Artifact Handoff

- Use approved artifacts as inputs to subsequent stages.
- Preserve requirement and task identifiers.
- Reference source artifacts explicitly.
- Do not depend on conversation history.
- Re-evaluate downstream artifacts when an upstream
  artifact changes.

## Specification Evolution

When an approved requirement changes:

1. Invoke the specification-evolution workflow.
2. Analyze impacts before applying changes.
3. Re-evaluate affected artifacts and task states.
4. Reassess the applicable stage gates.

## Constraints

- Do not regenerate valid approved artifacts.
- Do not skip lifecycle stages.
- Do not infer human approval.
- Do not silently resolve blocking decisions.
- Do not execute unauthorized actions.
- Do not invent missing specialized workflows.
- Follow project governance and engineering standards.

## Output

Report:

- Current lifecycle stage.
- Existing artifacts and their states.
- Stage gate evaluation.
- Missing or outdated artifacts.
- Blockers and required approvals.
- Next authorized action.
- Selected specialized workflow, if applicable.
