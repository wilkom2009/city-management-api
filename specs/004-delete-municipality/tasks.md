---
description: "Implementation tasks for physical, version-guarded municipality deletion"
---

# Tasks: Delete Municipality

**Input**: Approved design documents from `/specs/004-delete-municipality/`

**Prerequisites**: Approved `spec.md`, `plan.md`, `data-model.md`, `research.md`, `quickstart.md`, `contracts/openapi.yaml`, and `docs/decisions/004-delete-municipality.md`

**Decision baseline**: Preserve DEL-001 through DEL-014 and DEL-016. DEL-015 remains OPEN and non-blocking; no retention, archival, or purge behavior is included.

**Tests**: TDD is mandatory. Before each behavior implementation, run the named focused selector and record a failure for the intended missing behavior, then implement the minimum production change and rerun it.

## Phase 1: Setup (Shared Test and Configuration Baseline)

**Purpose**: Establish deterministic local/test configuration without enabling deletion dependency simulation in unconfigured production.

- [ ] T001 Add disabled-by-default municipality deletion simulator configuration binding placeholders, with no production business-code outcomes, to `src/main/resources/application.yaml` (DEL-014)
- [ ] T002 Create explicit local/test municipality dependency outcomes for unreferenced, referenced, and unavailable cases in `src/test/resources/application-test.yaml` without hardcoding those codes in production logic (DEL-014)

---

## Phase 2: Foundational (Versioned Retrieval and Shared Contracts)

**Purpose**: Add the shared version-aware representation and common deletion contracts that block every user story.

**Critical**: No deletion endpoint or audit behavior may be completed until the version migration, strong ETag derivation, and shared error contract are available.

### Tests for the Foundation

- [ ] T003 [P] Add deterministic strong ETag unit tests for UUID plus `Long` version, quoted format, version changes, and UUID distinction in `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityEtagTest.java` (DEL-016)
- [ ] T004 [P] Extend ETag, unchanged-body, and route-scope assertions for UUID/code retrieval, POST, and listing in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityRetrievalApiTest.java` (FR-005, FR-019, DEL-011)
- [ ] T005 [P] Extend shared Problem Details tests for the approved deletion error-code values and sanitized 500 responses in `src/test/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandlerTest.java` (DEL-012)
- [ ] T006 [P] Add Flyway PostgreSQL assertions for a non-null initialized `municipality.version` column in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityPersistenceIntegrationTest.java` (DEL-016)
- [ ] T007 Run `./mvnw -Dtest=MunicipalityEtagTest,MunicipalityRetrievalApiTest,GlobalRestExceptionHandlerTest,MunicipalityPersistenceIntegrationTest test` for `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityEtagTest.java` and the listed foundation tests, and record that the failures are for missing version/ETag/error behavior rather than unrelated setup errors

### Implementation for the Foundation

- [ ] T008 Create the forward-applicable Flyway version migration that adds and initializes non-null `bigint version` for existing municipality rows in `src/main/resources/db/migration/V2__add_municipality_version.sql` (DEL-016)
- [ ] T009 Add the controlled JPA `@Version Long version` state and expose it through a read-only getter in `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityEntity.java`
- [ ] T010 Create an immutable `MunicipalityEtag` domain record that enforces non-null UUID/`Long` version and formats the approved quoted opaque strong validator in `src/main/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityEtag.java` (DEL-016)
- [ ] T011 Carry persisted version through municipality mapping/retrieval without changing the `{id, code, name}` JSON schema in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityMapper.java` and `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityRetrievalService.java`
- [ ] T012 Add identical ETag headers to individual UUID and code retrieval responses while leaving POST and paginated listing responses unchanged in `src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java` (FR-005, DEL-011)
- [ ] T013 Add `INVALID_DELETION_REASON`, `INVALID_IF_MATCH`, `MUNICIPALITY_IN_USE`, `MUNICIPALITY_VERSION_MISMATCH`, `PRECONDITION_REQUIRED`, and `DEPENDENCY_CHECK_UNAVAILABLE` to `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/ApiErrorCode.java` (DEL-012)
- [ ] T014 Run `./mvnw -Dtest=MunicipalityEtagTest,MunicipalityRetrievalApiTest,GlobalRestExceptionHandlerTest,MunicipalityPersistenceIntegrationTest test` for `src/test/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityEtagTest.java` and the related foundation test files, fix only foundation defects, and retain the passing evidence

**Checkpoint**: Both individual retrieval routes expose one identical strong ETag per persisted UUID/version, all existing response bodies remain compatible, and Flyway versioning is established.

---

## Phase 3: User Story 1 - Delete an Erroneous Municipality (Priority: P1)

**Goal**: Permit an authenticated administrator to physically delete an eligible municipality by normalized business code and return 204.

**Independent Test**: With a valid JWT identity, ADMIN role, approved reason, and current strong ETag, delete by code, then prove the row and listing entry are absent and the released code can be registered again.

**Decision trace**: DEL-001, DEL-002, DEL-003, DEL-004, DEL-009, DEL-010, DEL-016; FR-001 through FR-005, FR-009, FR-010, FR-014 through FR-016.

### Tests for User Story 1

- [ ] T015 [P] [US1] Add service tests for normalized-code physical deletion, 204 eligibility, unknown code, released-code reuse, and no automatic retry in `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionServiceTest.java`
- [ ] T016 [P] [US1] Add ADMIN deletion API tests for 204/no body, retrieval/listing absence, code normalization, repeated deletion 404, and no DELETE body support in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityDeletionApiTest.java`
- [ ] T017 [P] [US1] Add JWT identity/ADMIN security tests proving unauthenticated 401, missing or blank `iss`/`sub` 401, READER 403, and authenticated-admin precedence before business validation in `src/test/java/com/wilkom/citymanagementapi/security/MunicipalityDeletionSecurityTest.java`
- [ ] T018 [P] [US1] Extend exact route-scope tests to allow DELETE only on `/by-code/{code}` and continue denying DELETE by UUID in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java`
- [ ] T019 [US1] Add PostgreSQL happy-path tests for physical row deletion, listing removal, and registration of the released code as a new UUID in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityDeletionIntegrationTest.java`; author them now but defer successful execution until the audit schema and listener infrastructure from T048-T054 are available
- [ ] T020 [US1] Run `./mvnw -Dtest=MunicipalityDeletionServiceTest,MunicipalityDeletionApiTest,MunicipalityDeletionSecurityTest,MunicipalityScopeTest,MunicipalityDeletionIntegrationTest test` for the US1 tests, including the T019 integration test's expected Red failure for the missing deletion behavior; do not expect successful audit-backed execution at this stage

### Implementation for User Story 1

- [ ] T021 [P] [US1] Create the immutable `MunicipalityDeletionCommand` record containing normalized code, approved reason, supplied If-Match, validated issuer, and validated subject with invariant enforcement in `src/main/java/com/wilkom/citymanagementapi/municipality/application/command/MunicipalityDeletionCommand.java` (DEL-009, DEL-010)
- [ ] T022 [P] [US1] Create a validated administrator actor value sourced only from JWT `iss` and `sub` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionActor.java` (DEL-010)
- [ ] T023 [P] [US1] Add `InvalidMunicipalityDeletionReasonException` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/InvalidMunicipalityDeletionReasonException.java`, `InvalidIfMatchException` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/InvalidIfMatchException.java`, `PreconditionRequiredException` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/PreconditionRequiredException.java`, `MunicipalityVersionMismatchException` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/MunicipalityVersionMismatchException.java`, `MunicipalityInUseException` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/MunicipalityInUseException.java`, and `MunicipalityDependencyCheckUnavailableException` in `src/main/java/com/wilkom/citymanagementapi/municipality/application/exception/MunicipalityDependencyCheckUnavailableException.java`
- [ ] T024 [US1] Implement the normalized-code, managed-entity physical deletion transaction shell, transaction-safe physical delete, and separate post-optimistic-lock existence classification in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionService.java`; do not expose a successful deletion path until T039 and the mandatory audit integration in T054 are complete (DEL-001, DEL-002, DEL-016)
- [ ] T025 [US1] Add ordered JWT identity extraction, ADMIN role evaluation, and code/reason/header construction to the code-specific DELETE method in `src/main/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityController.java`; expose the 204/no-body response only after the final T054 service wiring, with no temporary bypass of dependency or audit safeguards
- [ ] T026 [US1] Permit authenticated matching of only the code-specific DELETE route while retaining existing GET/POST role rules in `src/main/java/com/wilkom/citymanagementapi/security/SecurityConfiguration.java` (DEL-003, DEL-013)
- [ ] T027 [US1] Add sanitized RFC 9457 handlers for all User Story 1 failure paths and preserve existing exception mappings in `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandler.java`
- [ ] T028 [US1] Run `./mvnw -Dtest=MunicipalityDeletionServiceTest,MunicipalityDeletionApiTest,MunicipalityDeletionSecurityTest,MunicipalityScopeTest test` for `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityDeletionApiTest.java` and the related non-audit-dependent story tests, resolve independently testable core-flow defects, and retain the evidence; do not treat this checkpoint as end-to-end deletion success or as a deliverable increment

**Checkpoint**: T028 establishes independently testable US1 controller, security, command, routing, and service behavior. It is not a deletion-delivery checkpoint: final 204 success requires US2 safeguards from T039 and US3 schema, listener, and atomic persistence from T048-T054.

---

## Phase 4: User Story 2 - Prevent Unsafe Deletion (Priority: P1)

**Goal**: Reject referenced, unavailable, stale, missing-precondition, and malformed-precondition requests while preserving the municipality.

**Independent Test**: Exercise 400/409/412/428/503 cases independently and prove each rejection leaves the municipality and audit state unchanged while following DEL-013 precedence.

**Decision trace**: DEL-007, DEL-008, DEL-012, DEL-013, DEL-014, DEL-016; FR-004, FR-006 through FR-008, FR-017, FR-018.

### Tests for User Story 2

- [ ] T029 [P] [US2] Extend service tests with absent/blank/malformed/wildcard/multiple/weak/stale If-Match cases and DEL-013 multi-failure precedence in `src/test/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionServiceTest.java`
- [ ] T030 [P] [US2] Add simulator configuration and adapter tests for normalized keys, duplicate-key rejection, unsupported outcomes, explicit enablement, `REFERENCED`, `UNREFERENCED`, and `UNAVAILABLE` in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/SimulatedMunicipalityDeletionDependencyVerifierTest.java`
- [ ] T031 [P] [US2] Extend API tests for missing/invalid headers, unknown code precedence, referenced 409, unavailable/missing/throwing verifier 503, stale 412, and unchanged municipality state in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityDeletionApiTest.java`
- [ ] T032 [US2] Add PostgreSQL integration tests proving referenced/unavailable/stale/missing-precondition rejections create no audit row and leave the municipality unchanged in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityDeletionIntegrationTest.java`; defer successful execution until the V3 audit schema and audit persistence from T048 and T051 are present, and do not parallelize this task with other edits to the same test file
- [ ] T033 [US2] Add concurrency coverage for two deletes, stale update/delete races, no retry, code reuse with old ETag, exactly one audit row, and 404-versus-412 post-rollback classification in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityDeletionConcurrencyIntegrationTest.java`; successful execution depends on T039 and T048-T054
- [ ] T034 [US2] Run `./mvnw -Dtest=MunicipalityDeletionServiceTest,MunicipalityDeletionApiTest,SimulatedMunicipalityDeletionDependencyVerifierTest test` for the independently executable US2 unit/API tests, excluding audit-backed PostgreSQL integration tests, and record expected Red failures caused by missing unsafe-deletion behavior

### Implementation for User Story 2

- [ ] T035 [P] [US2] Create the `MunicipalityDeletionDependencyVerifier` port in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionDependencyVerifier.java` and explicit `REFERENCED`, `UNREFERENCED`, and `UNAVAILABLE` values in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionDependencyOutcome.java` (DEL-014)
- [ ] T036 [P] [US2] Create validated, configuration-bound simulator properties for enabled state, default outcome, and normalized per-code outcomes in `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityDeletionDependencySimulatorProperties.java`
- [ ] T037 [US2] Implement the explicitly enabled local/test simulator adapter with normalized duplicate detection and fail-closed semantics in `src/main/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/SimulatedMunicipalityDeletionDependencyVerifier.java` after T035 and T036 provide its port, outcomes, and configuration types (DEL-014)
- [ ] T038 [P] [US2] Create an If-Match parser that distinguishes missing 428, invalid/multiple/wildcard 400, and weak/strong syntax without treating the header as authorization in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityIfMatchParser.java` (DEL-013)
- [ ] T039 [US2] Update the deletion transaction in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionService.java` to enforce the exact DEL-013 order, optional-verifier 503 behavior, referential 409, and strong UUID/version comparison
- [ ] T040 [US2] Add 400/409/412/428/503 Problem Details mappings and exact approved messages without leaking internal detail in `src/main/java/com/wilkom/citymanagementapi/infrastructure/api/error/GlobalRestExceptionHandler.java`
- [ ] T041 [US2] After T035-T040 and the complete audit prerequisites T048-T054 are available, run `./mvnw -Dtest=MunicipalityDeletionServiceTest,MunicipalityDeletionApiTest,SimulatedMunicipalityDeletionDependencyVerifierTest,MunicipalityDeletionIntegrationTest,MunicipalityDeletionConcurrencyIntegrationTest test` for the US2 unit, API, simulator, PostgreSQL, and concurrency tests, resolve unsafe-deletion defects, and retain the passing evidence

**Checkpoint**: T034 establishes independently testable US2 parser, verifier, precedence, and API behavior. T041 is the final integrated US2 checkpoint and runs only after audit schema/listener infrastructure exists, proving all unsafe requests preserve both municipality and audit state.

---

## Phase 5: User Story 3 - Require Accountable Deletion History (Priority: P1)

**Goal**: Commit exactly one append-only audit snapshot in the same transaction as physical deletion, or roll both operations back.

**Independent Test**: Successful deletion leaves one durable audit row with the approved snapshot; forced listener/persistence failure returns sanitized 500 and leaves the municipality and no audit row; direct audit update/delete is rejected.

**Decision trace**: DEL-005, DEL-010, DEL-015 (OPEN, non-blocking); FR-011 through FR-015, SC-002, SC-007.

### Tests for User Story 3

- [ ] T042 [P] [US3] Add listener unit/slice tests for immutable event mapping, synchronous `BEFORE_COMMIT` participation, and mandatory save-and-flush behavior in `src/test/java/com/wilkom/citymanagementapi/audit/application/listener/MunicipalityDeletedEventListenerTest.java`
- [ ] T043 [P] [US3] Add PostgreSQL audit persistence tests for all required snapshot columns, UTC timestamp, no municipality foreign key, and surviving physical deletion in `src/test/java/com/wilkom/citymanagementapi/audit/infrastructure/persistence/MunicipalityDeletionAuditPersistenceIntegrationTest.java`
- [ ] T044 [US3] Extend deletion integration tests to inject audit insert failure, assert sanitized 500, assert municipality rollback, and assert no audit row commits in `src/test/java/com/wilkom/citymanagementapi/municipality/infrastructure/persistence/MunicipalityDeletionIntegrationTest.java`; sequence after T032 because both tasks edit the same file, and execute only with the T048-T054 audit infrastructure
- [ ] T045 [P] [US3] Add application-context startup tests proving absence of the mandatory audit listener fails startup in `src/test/java/com/wilkom/citymanagementapi/CityManagementApiApplicationTests.java`
- [ ] T046 [US3] Add database append-only tests proving direct `UPDATE` and `DELETE` on audit rows are rejected in `src/test/java/com/wilkom/citymanagementapi/audit/infrastructure/persistence/MunicipalityDeletionAuditPersistenceIntegrationTest.java` after or alongside the required T043 file update, without parallel edits to that same file
- [ ] T047 [US3] Run `./mvnw -Dtest=MunicipalityDeletedEventListenerTest,MunicipalityDeletionAuditPersistenceIntegrationTest,CityManagementApiApplicationTests test` and record expected Red failures caused by the intentionally missing audit event/listener/schema behavior, not Docker or unrelated setup failure; do not execute deletion-flow integration tests or expect success until T048-T054

### Implementation for User Story 3

- [ ] T048 [US3] Create the approved additive audit Flyway migration with UUID id, municipality snapshot columns, exact reason check `REGISTERED_BY_MISTAKE`, UTC `timestamptz`, indexes, and trigger-based `UPDATE`/`DELETE` rejection in `src/main/resources/db/migration/V3__create_municipality_deletion_audit.sql`; this migration is a prerequisite for T032, T033, T041, and audit integration execution (DEL-005)
- [ ] T049 [P] [US3] Create an immutable `MunicipalityDeletedEvent` snapshot containing municipality UUID/code/name, issuer/subject, reason, and injected UTC timestamp without a managed entity reference in `src/main/java/com/wilkom/citymanagementapi/municipality/domain/MunicipalityDeletedEvent.java`
- [ ] T050 [P] [US3] Create the append-only audit domain record with enforced required values and no mutation operations in `src/main/java/com/wilkom/citymanagementapi/audit/domain/MunicipalityDeletionAudit.java`
- [ ] T051 [US3] Create the persistence entity in `src/main/java/com/wilkom/citymanagementapi/audit/infrastructure/persistence/MunicipalityDeletionAuditEntity.java` and a save/read-only repository with no application update/delete methods in `src/main/java/com/wilkom/citymanagementapi/audit/infrastructure/persistence/MunicipalityDeletionAuditRepository.java` after T050 defines the audit domain shape; this is a prerequisite for audit-backed integration execution
- [ ] T052 [US3] Implement the synchronous `@TransactionalEventListener(phase = BEFORE_COMMIT)` listener using the T049 event and T050-T051 audit model/repository, saving and flushing in the existing transaction and propagating every failure in `src/main/java/com/wilkom/citymanagementapi/audit/application/listener/MunicipalityDeletedEventListener.java`
- [ ] T053 [US3] Add startup verification for mandatory audit-listener registration after T052 in `src/main/java/com/wilkom/citymanagementapi/audit/application/listener/MunicipalityDeletionAuditListenerRegistrationVerifier.java`
- [ ] T054 [US3] After T039 and T052-T053 are complete, publish the complete deletion event after managed deletion inside the shared transaction and rely on listener flush/commit before permitting 204 success in `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionService.java`
- [ ] T055 [US3] After T048-T054 and the integrated T041 US2 verification are complete, run `./mvnw -Dtest=MunicipalityDeletedEventListenerTest,MunicipalityDeletionAuditPersistenceIntegrationTest,MunicipalityDeletionIntegrationTest,CityManagementApiApplicationTests test` for the audit unit, persistence, rollback, and startup tests, resolve atomic-audit defects, and retain the passing evidence

**Checkpoint**: The listener, V3 schema, persistence, and startup registration are independently testable, but T055 is the integrated audit checkpoint. Together with T041, it proves that 204 occurs only after dependency, ETag/concurrency, and mandatory atomic audit safeguards are all active.

---

## Phase 6: Polish & Cross-Cutting Validation

**Purpose**: Complete contract/regression validation and preserve approval boundaries without implementing DEL-015.

- [ ] T056 Extend the cumulative contract checks to assert DELETE-by-code, no DELETE body, individual GET ETags, all approved statuses/error codes, and no POST/list ETags in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java`
- [ ] T057 Add regression assertions after T056 that no audit retention, archival, purge, cascade, UUID deletion, soft deletion, or new reason behavior was introduced in `src/test/java/com/wilkom/citymanagementapi/municipality/api/controller/MunicipalityScopeTest.java`
- [ ] T058 Run the complete prescribed verification `./mvnw clean test` defined by `pom.xml` from the repository root and record the exact result, including any Docker/Testcontainers or skipped-test gap
- [ ] T059 Re-run the approved quickstart selectors and scenarios with the commands in `specs/004-delete-municipality/quickstart.md`, recording reproducible evidence without modifying the approved quickstart
- [ ] T060 Compare the implemented route, headers, body, and responses against `specs/004-delete-municipality/contracts/openapi.yaml` and correct implementation/test drift only; do not modify the approved contract
- [ ] T061 Review `src/main/java/com/wilkom/citymanagementapi/municipality/application/service/MunicipalityDeletionService.java`, `src/main/java/com/wilkom/citymanagementapi/audit/application/listener/MunicipalityDeletedEventListener.java`, and related changed test files for package-by-feature boundaries, record invariants, controlled constructors, no `@Data` on JPA entities, unused imports, and absence of sensitive JWT/header logging
- [ ] T062 Confirm all implementation trace points preserve DEL-001 through DEL-014 and DEL-016 and explicitly leave DEL-015 unresolved by checking `docs/decisions/004-delete-municipality.md`; document any remaining verification gap in the implementation completion report

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No prerequisites.
- **Foundational (Phase 2)**: Depends on Phase 1 and blocks all deletion stories.
- **US1 core (Phase 3 through T028)**: Depends on Phase 2 and establishes independently testable controller, security, command, and service behavior; T028 is not a successful-delivery checkpoint.
- **US2 core (T029-T040)**: Depends on the deletion service from T024. T037 specifically depends on T035 and T036. T034 remains executable without audit integration.
- **US3 infrastructure (T042-T054)**: Depends on Phase 2 and T024; audit event/listener/storage work may proceed alongside US2 implementation, but T053 depends on T052 and T054 depends on T039 plus T052-T053.
- **Integrated safeguards (T041 and T055)**: T041 depends on T035-T040 and T048-T054. T055 depends on T048-T054 and the successful T041 execution. No audit-backed integration test expects success before these prerequisites.
- **Polish (Phase 6)**: Depends on the combined US1 + US2 + US3 integrated increment established by T041 and T055.

### User Story Dependency Graph

```text
Setup
  -> Foundational
       -> T024 US1 service boundary
            -> T039 US2 safeguards --------------------\
            -> T048-T053 US3 audit infrastructure       |-> T054 atomic integration
                                                        -> T041 integrated US2 verification
                                                           -> T055 integrated audit verification
                                                              -> Polish
```

Task-number order is TDD authoring order, not a guarantee that every integration test can execute immediately. US1, US2, and US3 together are the minimum deliverable increment. US1 and US3 cannot bypass US2 dependency, ETag, or optimistic concurrency safeguards, and US1 must never expose 204 before mandatory atomic audit persistence.

### Within Each Story

1. Write focused tests first.
2. Run the focused selector and verify a failure for the intended reason.
3. Implement the smallest approved behavior.
4. Re-run the focused selector.
5. Refactor without weakening tests or approved decisions.
6. Record reproducible verification evidence.

### Parallel Opportunities

- T003-T006 foundation test files can be authored in parallel.
- T015-T018 US1 unit/API/security/scope tests can be authored in parallel; T019 is audit-dependent and is sequenced for integrated execution.
- T029-T031 US2 unit/API/simulator tests can be authored in parallel; T032-T033 are audit-backed integration tasks and are not parallelizable with their required infrastructure.
- T035, T036, and T038 are separate production types and can be developed in parallel; T037 waits for T035 and T036.
- T042, T043, and T045 audit tests can be authored in parallel. T044 follows T032 in the same deletion integration file, and T046 follows or is co-located with T043 in the same audit persistence test file.
- T049 and T050 are separate immutable types and can be developed in parallel. T051 depends on T050; T052 depends on T049-T051; T053 depends on T052; T054 depends on T039 and T052-T053.
- T056 and T057 modify the same scope test file and therefore must be sequenced, not parallelized.

---

## Parallel Example: Focused US2 Test Authoring

```text
Task T029: service precedence and precondition tests
Task T030: simulator configuration/adapter tests
Task T031: deletion API rejection tests
```

Do not include T032, T033, or the successful T041 integration run in this parallel group; they require the US3 V3 schema, persistence, listener, and final transaction integration.

## Implementation Strategy

### MVP: One Integrated US1 + US2 + US3 Increment

1. Complete Setup and Foundational ETag/version work.
2. Develop independently focused US1 core, US2 safeguards, and US3 audit components with early Red-Green evidence.
3. Integrate T039 safeguards and T048-T054 audit infrastructure; do not expose a successful deletion path earlier.
4. Run T041 and T055 to prove dependency verification, ETag/precondition handling, optimistic concurrency, exact 204 behavior, atomic audit, rollback, code reuse, and append-only persistence.
5. Only this combined evidence constitutes an MVP/deliverable.

### Incremental Delivery

1. Foundation: strong individual-retrieval ETags with no existing body/creation/list regression.
2. Focused components: validate US1 flow, US2 guardrails, and US3 event/audit pieces independently without bypassing missing infrastructure.
3. One integrated deletion slice: combine all US1, US2, and US3 prerequisites and validate all success, rejection, concurrency, rollback, and audit guarantees.
4. Polish: contract, scope, and full Maven verification.

## Enterprise Completion Gates

- All behavior-changing tasks preserve Red-Green-Refactor evidence.
- Every approved functional requirement FR-001 through FR-019 is covered.
- The MVP includes US1, US2, and US3 together; no story is declared deliverable without dependency verification, strong ETag protection, optimistic concurrency control, and mandatory atomic audit persistence.
- T028 verifies only independent US1 behavior and never represents end-to-end deletion completion.
- T041 and audit-backed integration tests execute only after V3 schema, audit persistence, listener registration, and final transaction integration are available.
- Task dependencies form an acyclic execution graph: T024 → T039 and T048-T053 → T054 → T041 → T055.
- Successful deletion and audit commit atomically; all rejected paths preserve data.
- ETag behavior is identical for UUID and code retrieval and unchanged elsewhere.
- Audit rows are database-enforced append-only and independent of municipality deletion.
- Security, RFC 9457 codes, failure precedence, and sanitized internal errors are verified.
- Historical feature behavior and cumulative OpenAPI contract remain compatible.
- DEL-015 is explicitly unresolved and no retention behavior is implemented.
- `./mvnw clean test` is run and its actual result is reported; no success is inferred.
