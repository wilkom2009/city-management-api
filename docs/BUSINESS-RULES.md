# Business Rules

## Established Business Scope

The project manages three established business domains:

- municipalities;
- districts;
- streets.

These terms establish the business scope. They do not establish attributes, relationships, constraints, or workflows.

## Stable Rule Identifiers

Business rules use stable identifiers:

```text
BR-MUN-001 - Municipality rule
BR-DIS-001 - District rule
BR-STR-001 - Street rule
BR-CROSS-001 - Cross-domain rule
```

Identifiers must remain stable after validation. A rule must never be inferred from an entity name or implementation detail.

## Functional Sources

Approved feature specifications are the sources for business rules. Specifications must be maintained under `docs/specs/`.

Every rule must specify:

- a stable identifier;
- a status: `Established` or `Proposed`;
- a verifiable description;
- applicable conditions and exceptions;
- the source specification;
- impacts on API contracts, data, and tests.

## Proposed Rules

**Status: Proposed.**

No proposed rule is established until it is approved and linked to an approved feature specification.

Any rule proposed in a future specification or implementation must remain marked `Proposed` until validation is explicit.

## Established Municipality Rules

**Status: Established.**

The following rules are established by the approved [Municipality specification](specs/municipalities-draft.md).

### BR-MUN-001 — Municipality code

A municipality code is mandatory and user-provided. It contains between 6 and 10 ASCII alphanumeric characters, inclusive, after surrounding whitespace is trimmed. Internal whitespace and special characters are forbidden. The code is normalized to uppercase and uniqueness is case-insensitive.

- **Applicable conditions:** Creation and any future uniqueness check.
- **Exceptions:** None.
- **API impact:** Invalid codes use `400 Bad Request`; duplicate codes use `409 Conflict`.
- **Data impact:** Storage and database constraints preserve normalized codes and enforce uniqueness.
- **Test impact:** Validation, normalization, duplicate and concurrent duplicate scenarios are testable.

### BR-MUN-002 — Municipality name

A municipality name is mandatory. It contains 2 to 150 characters after surrounding whitespace is trimmed. Letters, including accented letters, spaces, apostrophes and hyphens are allowed. Digits and other characters are forbidden. Letter case is preserved. Duplicate municipality names are allowed.

- **Applicable conditions:** Creation and any future name update.
- **Exceptions:** None.
- **API impact:** Invalid names use `400 Bad Request`.
- **Data impact:** Storage preserves the trimmed, case-preserved name.
- **Test impact:** Boundary, character-set and whitespace scenarios are testable.

### BR-MUN-003 — Municipality identifier

Each municipality has a server-generated immutable UUID.

- **Applicable conditions:** Creation and retrieval.
- **Exceptions:** None.
- **API impact:** Retrieval uses the UUID as a path parameter; malformed UUIDs use `400`; unknown UUIDs use `404`.
- **Data impact:** A generated immutable identifier is stored and exposed.
- **Test impact:** Valid, malformed and unknown UUID scenarios are testable.

### BR-MUN-004 — Municipality scope

Municipality creation and retrieval are the confirmed initial operations. Update, delete, listing and pagination are out of scope.

- **Applicable conditions:** The approved municipality feature.
- **Exceptions:** None.
- **API impact:** Only the approved create and retrieve operations are defined.
- **Data impact:** No lifecycle or collection behaviors are established.
- **Test impact:** Only create, retrieve and their error paths are required.

### BR-MUN-005 — Municipality authorization

The `ADMIN` authority may create and retrieve municipalities. The `READER` authority may retrieve municipalities but may not create them.

- **Applicable conditions:** Every create and retrieve operation.
- **Exceptions:** None.
- **API impact:** Missing or invalid authentication uses `401`; insufficient permissions use `403`.
- **Data impact:** No internal user entities are defined.
- **Test impact:** Role, missing-token and invalid-token authorization scenarios are required.
