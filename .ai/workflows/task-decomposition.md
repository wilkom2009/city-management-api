# Task Decomposition Workflow

## Objective

Transform an approved technical plan into ordered,
verifiable and independently resumable tasks.

## Required Context

- Approved functional specification.
- Approved technical implementation plan.
- Relevant architecture decisions.
- Engineering standards.
- Current repository state.

## Process

1. Verify that the technical plan is approved.
2. Identify implementation prerequisites.
3. Decompose the plan into cohesive, verifiable tasks.
4. Identify task dependencies and execution order.
5. Define the required context for each task.
6. Define objectives, scope and constraints.
7. Define measurable acceptance criteria.
8. Identify blockers and unresolved decisions.
9. Verify requirements coverage and avoid duplication.
10. Define approval requirements according to risk.

## Constraints

- Preserve approved requirements and decisions.
- Apply appropriate task granularity.
- Avoid speculative tasks and unnecessary complexity.
- Preserve TDD and engineering standards.
- Make each task independently resumable.
- Do not silently resolve pending decisions.

## Output

Follow `.ai/templates/tasks-template.md`.

Generate tasks with an initial Pending status.
Keep the task decomposition document in Draft status.

## Approval Gate

Wait for explicit approval of the task decomposition.

Do not execute tasks or modify application code.