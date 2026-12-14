# Specification Evolution Workflow

## Objective

Analyze and propagate requirement changes while
preserving consistency across project artifacts
and existing implementation.

## Required Context

- Change request.
- Current approved specification.
- Relevant business rules.
- Approved technical plan.
- Task decomposition and execution state.
- Relevant ADRs and engineering standards.
- Current repository state.

## Process

1. Identify the current approved requirement.
2. Determine the exact requested change.
3. Identify directly impacted artifacts.
4. Identify indirect impacts and dependencies.
5. Inspect relevant implementation and tests.
6. Assess affected tasks and execution states.
7. Identify risks, regressions and blockers.
8. Define the required selective updates.
9. Identify artifacts that must remain unchanged.
10. Produce a Draft impact analysis report.

## Constraints

- Analyze the change before modifying artifacts.
- Preserve unaffected requirements and decisions.
- Preserve existing requirement and task identifiers.
- Avoid full document regeneration.
- Distinguish existing implementation from planned work.
- Support impact claims with repository evidence.
- Do not silently resolve pending decisions.
- Do not mark affected completed tasks as valid
  without re-evaluation.

## Output

Follow `.ai/templates/impact-analysis-template.md`.

## Approval Gate

Wait for explicit approval of the impact analysis
before applying any changes.

## After Approval

1. Update only the approved impacted artifacts.
2. Re-evaluate affected task states.
3. Verify consistency across updated artifacts.
4. Verify that unaffected artifacts remain unchanged.
5. Report applied changes and remaining blockers.

Do not implement application changes unless
explicitly authorized.
