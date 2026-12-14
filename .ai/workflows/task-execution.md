# Task Execution Workflow

## Objective

Execute approved tasks within a controlled,
verifiable and resumable process.

## Required Context

- Approved specification and technical plan.
- Approved task decomposition.
- Selected task contract and dependencies.
- Relevant engineering standards and ADRs.
- Current repository state.

## Pre-flight Check

- Verify task eligibility and authorization.
- Verify dependencies and required approvals.
- Identify blockers and missing prerequisites.
- Inspect existing code and uncommitted changes.
- Load only task-relevant context.

## Execution Process

1. Set the task status to In Progress.
2. Inspect relevant existing code before generation.
   - Search for equivalent behavior, not only names.
   - Identify reusable classes and methods.
   - Evaluate reuse, extension or creation.
   - Justify new components when reuse is unsuitable.
   - Identify the minimum necessary changes.
3. Execute within the approved task scope.
4. Apply TDD and engineering standards.
5. Record progress at meaningful checkpoints.
6. Verify all acceptance criteria.
7. Run relevant tests and quality checks.
8. Update the execution record.
9. Update the task status.

## Task States

- Pending: Not started.
- In Progress: Execution started.
- Blocked: A prerequisite or decision is missing.
- In Review: Verification or approval is pending.
- Done: All mandatory criteria are satisfied and
  required approvals are obtained.

Keep the task summary and task definition
statuses synchronized.

## Recovery

When resuming an interrupted task:

1. Recover its contract and execution record.
2. Inspect actual repository changes.
3. Compare recorded progress with actual evidence.
4. Identify completed and remaining work.
5. Resume without duplicating valid work.

## Constraints

- Do not exceed the authorized task scope.
- Preserve existing user changes.
- Do not silently resolve pending decisions.
- Never claim unexecuted tests have passed.
- Do not mark incomplete or blocked tasks Done.
- Do not commit or push without authorization.

## Execution Record

Record:

- Changes applied.
- Verification commands and actual results.
- Acceptance criteria status.
- Blockers and remaining work.

## Completion Gate

- Verify all mandatory acceptance criteria.
- Obtain human approval when required.
- Persist the final execution state.
- Stop before executing another task unless
  explicitly authorized.
- Update each acceptance criterion based on
  actual verification evidence.
- Remove or update resolved blockers across
  the related task document.
