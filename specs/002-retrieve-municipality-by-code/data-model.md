# Data Model: Retrieve Municipality by Business Code

## Municipality

Feature 002 reuses the existing Municipality model without adding or changing fields.

| Field | Type / storage | Required | Rules relevant to lookup |
|---|---|---:|---|
| `id` | UUID / PostgreSQL `uuid` | Yes | Immutable identifier; returned unchanged on code lookup. |
| `code` | String / `varchar(10)` | Yes | Trim, require 6–10 ASCII letters/digits, uppercase with `Locale.ROOT`, and store canonically. Existing uniqueness constraint remains authoritative. Lookup normalizes before querying. |
| `name` | String / `varchar(150)` | Yes | Existing validated value; returned unchanged on code lookup. |

### Code normalization and validation

1. Use the same trimming rule as Municipality construction.
2. Validate the trimmed value as 6–10 ASCII letters or digits.
3. Reject null, empty, whitespace-only, internal whitespace, punctuation, or non-ASCII letters as `INVALID_MUNICIPALITY_CODE`.
4. Normalize accepted letters to uppercase with `Locale.ROOT`.
5. Query the unique stored value with the normalized code.

Equivalent lowercase/uppercase and accepted surrounding-whitespace forms address the same stored municipality.

## Relationships and lifecycle

- No entity relationship changes.
- No schema or migration changes.
- Code lookup is read-only and does not change Municipality state, including on failure.
- UUID and code both retrieve the same immutable record.
- No update, deletion, listing, pagination, creation, or user state is introduced.

## Authorized user

An authenticated JWT principal with exact `ADMIN` or `READER` role may perform the lookup. Existing authentication, authority conversion, stateless processing, 401 handling, and 403 handling are unchanged.

## Stable HTTP error outcomes

| HTTP status | `errorCode` | Source condition |
|---:|---|---|
| 400 | `INVALID_MUNICIPALITY_CODE` | Complete code route receives a value violating existing code rules. |
| 400 | `INVALID_MUNICIPALITY_ID` | The incomplete one-segment `/by-code` path is handled by the UUID route. |
| 401 | `UNAUTHENTICATED` | Missing or invalid bearer token. |
| 403 | `FORBIDDEN` | Authenticated principal lacks ADMIN and READER. |
| 404 | `MUNICIPALITY_NOT_FOUND` | A valid normalized code does not identify a municipality. |
| 500 | `INTERNAL_ERROR` | Unexpected server failure; existing sanitized response is reused. |

Feature 001 codes and outcomes remain valid: registration, UUID lookup, duplicate code, validation, and invalid UUID behavior are unchanged.
