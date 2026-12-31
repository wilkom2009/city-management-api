# Business Decision Log — Administrative Subdivision Reference Data

## Context

**Feature:** 005-administrative-subdivision-reference-data

**Assessment status:** NEEDS CLARIFICATION — Final catalog code approval pending

**Approval source:** Human-reviewed Requirements Assessment

**Date:** 2026-12-31

**Related decisions:** [Municipality Lifecycle](005-009-municipality-lifecycle.md)

## Business Objective

Establish a reliable administrative subdivision reference
catalog to support territorial municipality identification,
future territorial name uniqueness and controlled migration
of existing municipality records.

Preserve existing municipality registration, retrieval
and deletion behavior during the transition.

## Approved Decisions

### F005-CL-001 — Initial Reference Catalog

The initial catalog contains 16 active administrative
subdivisions covering three countries.

- Spain: provinces.
- France: departments.
- Togo: prefectures.

The catalog is intentionally non-exhaustive.

Reference data must be maintained through versioned
Flyway migrations.

The Data Owner is responsible for validating reference
data before deployment.

#### Initial catalog

| Country | Internal code | Official name    | Official code | Code status |
| ------- | ------------- | ---------------- | ------------- | ----------- |
| ES      | ES-BCN        | Barcelona        | 08            | APPROVED    |
| ES      | ES-GIR        | Girona           | 17            | APPROVED    |
| ES      | ES-LLE        | Lleida           | 25            | PROPOSED    |
| ES      | ES-TAR        | Tarragona        | 43            | PROPOSED    |
| ES      | ES-MAD        | Madrid           | 28            | PROPOSED    |
| FR      | FR-BDR        | Bouches-du-Rhône | 13            | PROPOSED    |
| FR      | FR-HGA        | Haute-Garonne    | 31            | PROPOSED    |
| FR      | FR-GIR        | Gironde          | 33            | APPROVED    |
| FR      | FR-NOR        | Nord             | 59            | PROPOSED    |
| FR      | FR-PAR        | Paris            | 75            | APPROVED    |
| TG      | TG-AVE        | Avé              | null          | APPROVED    |
| TG      | TG-AMO        | Amou             | null          | APPROVED    |
| TG      | TG-LAC        | Lacs             | null          | APPROVED    |
| TG      | TG-VO         | Vo               | null          | APPROVED    |
| TG      | TG-ZIO        | Zio              | null          | APPROVED    |
| TG      | TG-KOZ        | Kozah            | null          | APPROVED    |

Official identifiers must remain null when an authoritative
value has not been verified.

Internal identifiers must never be substituted for
official identifiers.

#### Authoritative reference sources

- [Spain — Instituto Nacional de Estadística](https://www.ine.es/daco/daco42/codmun/cod_ccaa_provincia.htm)
- [France — INSEE](https://www.insee.fr/fr/statistiques/fichier/8589851/contenu_RP2022_migdep.pdf)
- [Togo — INSEED, Annuaire statistique national 2022](https://inseed.tg/download/5461/?tmstv=1755244318)

### F005-CL-002 — Subdivision Identification

Each administrative subdivision must have:

- A technical UUID.
- A globally unique and immutable business code.
- An official name.
- An ISO 3166-1 alpha-2 country code.
- An optional official administrative code.
- An active status.

The business code must comply with the following format:

`^[A-Z]{2}-[A-Z0-9]{2,10}$`

Business code normalization must:

- Remove leading and trailing whitespace.
- Convert letters to uppercase.
- Preserve the country prefix.
- Reject invalid formats.

The country prefix must match the subdivision country code.

Business codes must be explicitly assigned.

Dynamic generation from subdivision names is prohibited.

Official codes must be stored as text to preserve
leading zeros and external nomenclature.

### F005-CL-003 — Read API Contract

Expose the following read-only endpoints:

- GET /api/v1/administrative-subdivisions
- GET /api/v1/administrative-subdivisions/{code}

The collection endpoint supports an optional
countryCode query parameter.

Examples:

- GET /api/v1/administrative-subdivisions?countryCode=TG
- GET /api/v1/administrative-subdivisions?countryCode=ES
- GET /api/v1/administrative-subdivisions/TG-AMO

Only active subdivisions must be accessible.

| Condition                          | HTTP status |
| ---------------------------------- | ----------- |
| Successful collection retrieval    | 200         |
| Successful individual retrieval    | 200         |
| Invalid country code format        | 400         |
| Valid country without subdivisions | 200         |
| Unknown subdivision                | 404         |
| Inactive subdivision               | 404         |

All errors must follow the existing API error conventions.

### F005-CL-004 — Authorization

Subdivision retrieval requires a valid authenticated
identity with at least one authorized role.

Authorized roles:

- ADMIN
- READER

| Condition                                | HTTP status             |
| ---------------------------------------- | ----------------------- |
| Missing authentication                   | 401                     |
| Invalid authentication                   | 401                     |
| Authenticated without an authorized role | 403                     |
| Authorized request                       | Applicable API response |

Existing authentication and authorization conventions
must be preserved.

No additional security role is introduced by this feature.

### F005-CL-005 — Response, Pagination and Ordering

The public subdivision representation contains:

- code
- name
- countryCode
- officialCode

The officialCode property must be present even when null.

Technical UUIDs and the active status must not be exposed.

Collection retrieval must always be paginated.

Reuse Feature 003 conventions for:

- Pagination parameters.
- Default page size.
- Maximum page size.
- Pagination metadata.
- Pagination validation.
- Error responses.

Default ordering must be deterministic:

1. countryCode ascending.
2. name ascending.
3. code ascending.

Filtering must occur before pagination and counting.

Invalid pagination parameters must return HTTP 400.

An empty result must return HTTP 200 with an empty page.

Individual retrieval must return the subdivision
representation without a pagination envelope.

## Decision Status

| ID          | Decision                         | Status   | Blocking stage         |
| ----------- | -------------------------------- | -------- | ---------------------- |
| F005-CL-001 | Catalog selection                | APPROVED | None                   |
| F005-CL-001 | Remaining internal codes         | PENDING  | Reference data seeding |
| F005-CL-002 | Identification and normalization | APPROVED | None                   |
| F005-CL-003 | Read API contract                | APPROVED | None                   |
| F005-CL-004 | Authorization                    | APPROVED | None                   |
| F005-CL-005 | Response and pagination          | APPROVED | None                   |

## Approved Architectural Direction

The following guidance applies to technical planning:

- Preserve the existing modular monolith architecture.
- Follow established package-by-feature conventions.
- Use PostgreSQL as the persistence technology.
- Use versioned Flyway migrations.
- Introduce a dedicated administrative_subdivision table.
- Enforce business code uniqueness at database level.
- Introduce a nullable administrative_subdivision_id
  foreign key in the municipality table.
- Prevent deletion of referenced subdivisions.
- Preserve existing associations when a subdivision
  becomes inactive.
- Reuse existing security and pagination infrastructure.
- Preserve existing API contracts and regression coverage.

## Human Technical Design Review Amendments

No technical design amendments have been approved yet.

Technical design decisions resulting from subsequent
human review must be recorded in this section.

## Governance

The following capabilities are explicitly outside
the scope of Feature 005:

- Administrative subdivision creation through the API.
- Administrative subdivision modification through the API.
- Administrative subdivision deletion through the API.
- External reference data synchronization.
- Complete territorial hierarchy management.
- Automatic assignment of existing municipalities.
- Mandatory subdivision membership.
- Territorial municipality name uniqueness.
- Municipality registration V2.
- Municipality update and update auditing.

Feature 006 owns existing-data reconciliation.

Feature 007 owns mandatory subdivision membership,
territorial name uniqueness and registration V2.

Feature 008 owns conditional municipality updates
and transactional update auditing.

Feature 009 owns centralized audit history
and audit access control.

Preserve decision identifiers throughout specification,
planning, task generation and implementation.

Do not silently override approved decisions.

Report contradictions for human review.

Open decisions must remain explicitly identifiable.

This decision record does not authorize implementation.
