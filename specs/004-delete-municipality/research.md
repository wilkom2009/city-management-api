# Phase 0 Research: Delete Municipality

## Approved context

The research starts from approved DEL-001 through DEL-013 and the approved
architecture: modular monolith, Spring `ApplicationEventPublisher`, synchronous
`BEFORE_COMMIT` transaction listener, shared PostgreSQL transaction, dedicated
Audit module, Flyway, and no Kafka or Transactional Outbox. Historical
specifications and decision logs remain unchanged.

## DEL-014 — Dependency simulation mechanics

**Decision**: APPROVED on 2026-12-26. Use the feature-owned synchronous
`MunicipalityDeletionDependencyVerifier` port with `REFERENCED`,
`UNREFERENCED`, and `UNAVAILABLE`, backed by
`SimulatedMunicipalityDeletionDependencyVerifier`. The adapter is explicitly
enabled only in local/test environments, normalizes configured municipality
codes, and returns `UNREFERENCED` as its default only when simulation is
enabled. A missing verifier or verification failure fails closed with 503.

**Rationale**:

- A port keeps the temporary simulation replaceable without coupling deletion
  orchestration to a test double or future transport.
- Code-specific outcomes exercise all approved scenarios deterministically.
- Explicit enablement prevents an unconfigured simulator from silently
  authorizing production deletion. Absence or failure maps to HTTP 503.
- A bound configuration record is type-safe and requires no new dependency,
  database table, public endpoint, or persistence model.

**Configuration shape**:

```yaml
municipality:
  deletion:
    dependency-simulator:
      enabled: true
      default-outcome: UNREFERENCED
      outcomes:
        AB1234: UNREFERENCED
        CD5678: REFERENCED
        EF9012: UNAVAILABLE
```

The YAML examples exist only for local/test configuration. Configuration keys
are normalized and validated. Duplicate normalized keys and unsupported
outcomes are configuration errors. No municipality code is hardcoded in
production logic, and a production environment does not enable this adapter.

**Alternatives considered**:

| Alternative | Trade-off |
|---|---|
| One global simulator mode | Smaller configuration, but cannot represent referenced and unreferenced municipalities in the same process; poor API/concurrency testing fidelity. |
| Database-backed simulation table | Supports per-record scenarios at runtime, but adds an administrative data model, migration, and mutation surface not required by the approved feature. |
| Test-only replacement bean with Mockito | Excellent for unit tests but leaves no functional production implementation for the approved initial simulator and is not an application design. |
| Default all codes to `UNREFERENCED` without explicit enablement | Makes the feature permissive when configuration is absent and violates the fail-closed intent. |

**Approval status**: APPROVED as part of the overall technical implementation
plan approved by Wilson Koffi KOMLAN on 2026-12-26.

## DEL-016 — Strong ETag generation strategy

**Decision**: APPROVED on 2026-12-26. Generate a quoted strong ETag from the
immutable municipality UUID and JPA `@Version` value of type `Long`. Do not
hash business attributes. All representation-changing writes must invalidate
the ETag through the version field.

GET by UUID and GET by business code expose the same validator. DELETE compares
the parsed validator with the current UUID/version, then deletes the managed
versioned entity. JPA optimistic locking, not a pessimistic lock, protects the
delete against a concurrent change. If optimistic locking fails, the outer
transaction rolls back; a separate transaction re-evaluates existence to
distinguish 404 from 412. The operation is never automatically retried.

**Rationale**:

- The UUID and version uniquely identify the persisted row state and detect every
  representation-changing write.
- Equivalent UUID and code retrieval responses have the same fields, therefore
  the same validator.
- The immutable UUID makes old validators invalid when a deleted code is reused.
- JPA versioning provides standard optimistic delete protection and requires
  no retry abstraction.
- The validator is not an authorization credential or a business-data hash.

**Alternatives considered**:

| Alternative | Trade-off |
|---|---|
| SHA-256 over UUID, code, and name | Changes with business fields but introduces coupling between serialization inputs and validation; requires pessimistic locking unless another concurrency mechanism is added. Rejected by the approved decision. |
| ETag from UUID only | Simple and protects code reuse, but fails to change when a mutable representation field such as name changes. Reject. |
| ETag from JSON serialization bytes | Closest to wire bytes, but ties generation to serializer formatting and risks different validators if serialization differs between endpoint implementations. |
| Timestamp or random nonce | Weak unless persisted; timestamps can collide and random values require schema/state. |
| Hash without UUID | Can allow a later row reusing the same business values to match an old validator. Reject. |

**Concurrency implications**:

- Concurrent deletes use the same JPA version. At most one managed-delete
  commit succeeds; an optimistic-lock loser rolls back and is classified after
  a separate existence check.
- A concurrent registration cannot reuse the code until the first physical
  delete commits because the existing unique key is still present. A stale
  validator for the old UUID cannot match a newly registered row.
- A concurrent representation-changing update increments the version, so the
  delete cannot commit with the stale supplied version.

**Approval status**: APPROVED as part of the overall technical implementation
plan approved by Wilson Koffi KOMLAN on 2026-12-26.

## Audit atomicity and append-only persistence

**Decision**: The Municipality service publishes a stable deletion event inside
its single transaction. The Audit listener uses
`@TransactionalEventListener(phase = BEFORE_COMMIT)` and saves/flushes the audit
record in the existing transaction. It does not query the municipality table,
start a new transaction, or use `REQUIRES_NEW`.
Mandatory listener registration is verified at application startup. Missing
registration, listener failure, or persistence failure propagates to guarantee
rollback.

**Rationale**:

- This directly follows the approved Spring ApplicationEventPublisher and
  `BEFORE_COMMIT` architecture.
- Flushing in the listener exposes constraint/connection failures before 204.
- The event snapshot remains valid after physical deletion and avoids audit
  coupling to an absent entity.
- A database-enforced append-only rule protects the audit record beyond
  application access controls.

**Alternatives considered**:

| Alternative | Trade-off |
|---|---|
| `AFTER_COMMIT` listener | Cannot roll back municipality deletion when audit fails; contradicts approved atomicity. Reject. |
| Direct Audit repository call from Municipality service | Simpler technically but introduces cross-feature persistence coupling and violates the approved event/audit direction. Reject. |
| `REQUIRES_NEW` audit transaction | Can commit audit for a later rollback or audit a deletion that did not commit. Reject. |
| Application-only append-only repository | Reduces migration complexity, but a later code path or direct database write could update/delete audit rows. Database enforcement is recommended. |

**Approval status**: DEL-005 is CONFIRMED and APPROVED. The event/transaction
architecture and Flyway V3 append-only migration mechanism are included in the
overall technical plan approved by Wilson Koffi KOMLAN on 2026-12-26.

## Failure precedence implementation

**Decision**: Preserve DEL-013 as an explicit sequence:

1. Spring JWT authentication, then endpoint-level `iss`/`sub` identity
   validation.
2. ADMIN role authorization.
3. Business-code normalization/validation.
4. Deletion-reason validation.
5. Municipality existence lookup.
6. If-Match presence.
7. If-Match syntax.
8. Dependency availability.
9. Referential integrity.
10. Strong ETag comparison.
11. Delete/event/audit flush/commit.

This sequence means the DELETE route is matched as authenticated so a
missing/blank subject can be classified as 401 before a role check can produce
403. Only this route adopts endpoint-level role evaluation; existing endpoints
keep their current security matchers.

**Rationale**: This avoids a security-filter 403 masking a higher-priority 401
for a token whose subject claim is unusable. It remains deny-by-default and does
not relax the operation to any authenticated user because endpoint logic
requires `ROLE_ADMIN` before business-data access.

**Alternatives considered**: A custom JWT validator would enforce subject
globally and alter unrelated authentication behavior. A normal ADMIN matcher
would authorize before subject validation and contradict DEL-013. A custom
pre-authorization filter is technically possible but adds a duplicated
security path for one endpoint.

## Performance and operational research

- No approved latency or throughput target exists, so this plan does not create
  one.
- The simulator is in-process and side-effect free.
- The audit insert is constant-time; two audit indexes support bounded lookup
  without affecting the delete's correctness.
- Optimistic concurrency does not hold a row lock across dependency
  verification. A future network-backed verifier still requires a separate
  timeout and failure-mode review before replacement.

## Open non-blocking governance issue

DEL-015 remains OPEN. This feature guarantees durable append-only audit history
but does not define retention duration, archival location, purge authorization,
or legal/compliance ownership. The database append-only rule must not be
weakened until a separately approved retention policy and migration exist.
