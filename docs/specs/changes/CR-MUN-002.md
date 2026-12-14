# Impact Analysis — Municipality Code Length Evolution

## Metadata

- Change ID: CR-MUN-002
- Status: Approved
- Source specification: [Municipality specification](../municipalities-draft.md)
- Related technical plan: [Municipality implementation plan](../municipalities-plan.md)
- Related task decomposition: [Municipality tasks](../municipalities-tasks.md)

## 1. Change Request

- Current requirement: Municipality codes contain exactly 6 ASCII alphanumeric characters after surrounding whitespace is trimmed.
- Requested requirement: Municipality codes contain between 6 and 10 ASCII alphanumeric characters, inclusive, after surrounding whitespace is trimmed.
- Business justification: Not provided.

## 2. Requirement Delta

| Requirement ID | Before                                  | After                                                                       |
| -------------- | --------------------------------------- | --------------------------------------------------------------------------- |
| REQ-MUN-003    | Exactly 6 ASCII alphanumeric characters | 6 to 10 ASCII alphanumeric characters, inclusive                            |
| AC-MUN-003     | Reject codes not exactly 6 characters   | Accept code lengths 6 through 10 and reject 5 and 11 or other invalid forms |
| BR-MUN-001     | Exactly 6 ASCII alphanumeric characters | 6 to 10 ASCII alphanumeric characters, inclusive                            |

## 3. Impacted Artifacts

| Artifact                   | Impact                                                                                          | Evidence                                                             | Required change                                                                    |
| -------------------------- | ----------------------------------------------------------------------------------------------- | -------------------------------------------------------------------- | ---------------------------------------------------------------------------------- |
| Municipality specification | Defines the authoritative code boundary and acceptance criterion                                | `REQ-MUN-003` and `AC-MUN-003` in `municipalities-draft.md`          | Accept 6 through 10 and reject 5, 11 or invalid character forms                    |
| Business rules             | `BR-MUN-001` repeats the code requirement                                                       | `docs/BUSINESS-RULES.md`                                             | Update the length boundary while preserving trimming, normalization and uniqueness |
| Technical plan             | Defines domain, persistence, migration and verification work                                    | The municipality plan maps code validation to domain and persistence | Include CR-MUN-002 migration, boundary and compatibility verification              |
| Municipality tasks         | Completed implementation tasks contain exact-six contracts and T09 verifies acceptance criteria | T03/T04/T05/T06 are Done; T09 is Pending                             | Preserve history, re-evaluate affected work and add T11                            |
| Municipality domain        | Exact length is enforced in `Municipality.java`                                                 | `CODE_LENGTH = 6` and exact-length validation are present            | Replace exact length with inclusive 6-to-10 validation                             |
| JPA persistence            | Code column mapping is exact 6                                                                  | `MunicipalityEntity` declares length 6                               | Set mapping to length 10                                                           |
| Flyway V1                  | V1 stores `VARCHAR(6)` and checks exactly six characters                                        | `V1__create_municipality.sql`                                        | Preserve V1 unchanged and add V2                                                   |

## 4. Implementation and Test Impact

| Component         | Current state                                                | Required change                                                         |
| ----------------- | ------------------------------------------------------------ | ----------------------------------------------------------------------- |
| Domain validation | Rejects every length other than 6                            | Accept 6, 7, 8, 9 and 10; reject 5 and 11 or invalid characters         |
| JPA mapping       | `length = 6`                                                 | `length = 10`                                                           |
| PostgreSQL schema | `VARCHAR(6)` and `{6}` format constraint                     | V2 widens storage to `VARCHAR(10)` and uses a 6-to-10 format constraint |
| Normalization     | Trim and uppercase with `Locale.ROOT`                        | Preserve unchanged                                                      |
| Uniqueness        | Case-insensitive normalized code through database uniqueness | Preserve `uk_municipalities_code` and concurrent duplicate handling     |
| HTTP contract     | Existing status and RFC 9457 taxonomy                        | Preserve unchanged; invalid 5/11 codes produce `400 VALIDATION_ERROR`   |
| Tests             | Existing exact-six and 7-character rejection cases           | Cover every valid length 6 through 10 and reject 5 and 11               |

## 5. Task Impact

| Task ID | Current status | Impact                                                                               | Required action                                                                                   |
| ------- | -------------- | ------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------- |
| T03     | Done           | Historical exact-six persistence implementation is superseded for evolution purposes | Preserve execution history and re-evaluate in T11                                                 |
| T04     | Done           | Historical exact-six domain implementation is superseded for evolution purposes      | Preserve execution history and re-evaluate in T11                                                 |
| T05     | Done           | Coordination remains structurally reusable                                           | Re-evaluate normalized 6-to-10 and duplicate behavior in T11                                      |
| T06     | Done           | HTTP contract is reusable; code boundary tests require evolution                     | Preserve execution history and re-evaluate in T11                                                 |
| T07     | Done           | No error-status or taxonomy change                                                   | Preserve unchanged and rerun relevant regressions                                                 |
| T08     | Pending        | No direct code-length change                                                         | Preserve unresolved deferred findings                                                             |
| T09     | Pending        | Acceptance criteria must include every valid code length                             | Update and execute only after T11                                                                 |
| T10     | Pending        | No direct code-length change                                                         | Preserve unresolved deferred findings                                                             |
| T11     | Done           | Dedicated evolution implementation and migration task                                | Preserve T11 execution evidence and defer mixed-version runtime verification to T10 |

## 6. Unaffected Artifacts

| Artifact                                                  | Reason to preserve                        |
| --------------------------------------------------------- | ----------------------------------------- |
| Municipality name rules                                   | CR-MUN-002 changes code length only       |
| UUID, create/retrieve and duplicate-name behavior         | No requested change                       |
| API operations and RFC 9457 status/error taxonomy         | No requested change                       |
| JWT, `ADMIN`, `READER` and security architecture          | No requested change                       |
| ADR 001, ADR 002 and ADR 003                              | No architecture decision changes          |
| T01/T02/T03/T04/T05/T06/T07 historical execution records  | Preserve completed implementation history |
| T08, T10, and unresolved identity-provider/HTTPS findings | Deferred and unrelated to this change     |

## 7. Risks and Blockers

| Risk or blocker                                  | Classification                 | Impact                                                                                             | Proposed resolution                                                                     |
| ------------------------------------------------ | ------------------------------ | -------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------- |
| V1 checksum or migration history modification    | Confirmed migration constraint | Deployed databases may reject a changed V1 checksum                                                | Preserve V1 exactly and add V2                                                          |
| Existing rows are valid under V1                 | Confirmed compatibility fact   | Existing 6-character rows must remain readable and unique                                          | Test V1-to-V2 migration with existing rows                                              |
| Mixed application/schema versions during rollout | Potential deployment risk      | A new or old application instance may encounter V1 or V2 constraints                               | Document the inferred matrix in T11 and runtime-verify actual combinations in T10         |
| Downgrading after V2                             | Confirmed rollback limitation  | V2 widens constraints and is not automatically reversible; database/application downgrade may fail | Require data-preserving forward-fix recovery; do not delete data or downgrade destructively |
| External fixed-width consumers                   | Potential compatibility risk   | 7-to-10-character codes may exceed consumer assumptions                                            | Require consumer inventory or compatibility verification before rollout                 |
| JPA/domain/database boundary drift               | Implementation risk            | Inconsistent acceptance may expose invalid persisted values or reject valid values                 | Test all boundaries in domain, HTTP and PostgreSQL                                      |

## 8. Change Propagation Sequence

1. Update approved specification and business rule.
2. Update the technical plan and task decomposition.
3. Create T11 as the dedicated evolution task.
4. Update T09 with explicit 6-through-10 code acceptance.
5. Preserve T03 through T07 execution history and deferred T08/T10 findings.
6. Implement T11 only under a separate execution approval.

## 9. Consistency and Regression Verification

- [x] Updated requirements are consistent.
- [x] Business rules reflect the approved change.
- [x] Technical plan remains aligned.
- [x] T09 acceptance criteria cover 6 through 10.
- [x] T11 documents migration and distinguishes runtime-verified migration evidence from inferred mixed-version compatibility.
- [x] T11 defers executable mixed-version runtime verification to T10.
- [x] T11 documents rollback limitations and data-preserving forward-fix recovery.
- [x] Existing V1 remains unchanged.
- [x] Unrelated requirements and deferred findings remain unchanged.

## 10. Approval

- Status: Approved
- Approved by: User
- Approval date: 2026-12-08

## 11. Change Execution Record

- Updated artifacts:
  - `docs/specs/municipalities-draft.md`
  - `docs/BUSINESS-RULES.md`
  - `docs/specs/municipalities-plan.md`
  - `docs/specs/municipalities-tasks.md`
  - `docs/specs/changes/CR-MUN-002.md`
- Verification evidence:
  - T11 implementation evolved domain, JPA and Flyway V1-to-V2 behavior.
  - Runtime verification confirmed V1 migration preserves existing 6-character data and V2 accepts 6-to-10-character codes.
  - Sequential and concurrent normalized duplicate-code tests were parameterized for lengths 6 through 10.
  - `mvn clean test` passed with 86 tests, 0 failures, 0 errors and 0 skipped.
  - Mixed application/schema runtime combinations remain unexecuted and are deferred to T10.
  - T11 status and historical evidence were synchronized across the change request and task decomposition.
- Unchanged artifacts:
  - V1 migration
  - Unrelated requirements
  - ADRs
  - T08 and T10 deferred findings
- Remaining work:
  - T10 must runtime-verify mixed application/schema rollout combinations and production HTTPS separately.
  - T11 implementation and data-preserving migration/rollback verification are complete.
- Blockers:
  - None for T11 implementation.
