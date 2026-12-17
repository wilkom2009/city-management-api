# Feature Specification: Retrieve Municipality by Business Code

**Feature Branch**: `learning/spec-kit-from-scratch`

**Created**: 2026-12-17

**Status**: Approved

**Input**: User description: "Enable municipality retrieval by business code. ADMIN and READER users must be able to retrieve an existing municipality using its unique business code instead of its UUID. Reuse the existing code normalization and validation rules. Distinguish invalid codes from valid but unknown codes. Preserve existing municipality registration and UUID-based retrieval behavior."

## Approved API Decisions

- Code-based retrieval uses `GET /api/v1/municipalities/by-code/{code}`.
- `{code}` is a required path parameter.
- An invalid code returns HTTP 400 with error code `INVALID_MUNICIPALITY_CODE`.
- A valid normalized code with no registered municipality returns HTTP 404 with error code `MUNICIPALITY_NOT_FOUND`.
- A request to `GET /api/v1/municipalities/by-code` with no `{code}` segment follows the existing UUID route behavior and returns HTTP 400 with error code `INVALID_MUNICIPALITY_ID`.
- Error response structure and security behavior reuse the existing application conventions.
- The existing UUID-based retrieval route and contract are unchanged.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Retrieve a municipality by code (Priority: P1)

An ADMIN or READER uses a municipality's business code to find its existing record without knowing its UUID.

**Why this priority**: Finding a municipality by the code already known to the user is the central value of this feature.

**Independent Test**: Retrieve a known municipality by code as each permitted role and compare the returned details with the existing UUID-based retrieval.

**Acceptance Scenarios**:

1. **Given** a registered municipality, **When** an ADMIN retrieves it by its business code, **Then** the municipality's UUID, normalized code, and name are returned.
2. **Given** the same municipality, **When** a READER retrieves it by its business code, **Then** the same details are returned.
3. **Given** a registered code, **When** an authorized user supplies an equivalent code with different letter case or surrounding whitespace accepted by the existing rules, **Then** the same municipality is returned.
4. **Given** an existing municipality, **When** an authorized user retrieves it by code and by UUID, **Then** both results identify the same municipality and contain the same details.

---

### User Story 2 - Understand unsuccessful lookups (Priority: P2)

An ADMIN or READER can tell whether a lookup failed because the supplied code is invalid or because no municipality has that valid code.

**Why this priority**: Distinguishable outcomes help users correct an invalid code or recognize that the municipality is not registered.

**Independent Test**: Submit invalid codes and valid, unregistered codes as an authorized user and verify that the two outcomes are distinguishable.

**Acceptance Scenarios**:

1. **Given** a code that violates the existing validation rules, **When** an authorized user requests `GET /api/v1/municipalities/by-code/{code}`, **Then** the system returns HTTP 400 with error code `INVALID_MUNICIPALITY_CODE`.
2. **Given** a valid code that has no registered municipality after normalization, **When** an authorized user requests the code-based route, **Then** the system returns HTTP 404 with error code `MUNICIPALITY_NOT_FOUND`.
3. **Given** an encoded code value that is empty or becomes whitespace-only after decoding, **When** the request reaches the code-based lookup, **Then** the system returns HTTP 400 with error code `INVALID_MUNICIPALITY_CODE`.
4. **Given** a request to `GET /api/v1/municipalities/by-code` with no `{code}` path segment, **When** the system resolves the request, **Then** it follows the existing UUID route as the value `by-code` and returns HTTP 400 with error code `INVALID_MUNICIPALITY_ID`.

---

### User Story 3 - Preserve access controls and existing workflows (Priority: P3)

Existing registration and UUID-based retrieval remain available under their current rules, and code-based retrieval is limited to authorized users.

**Why this priority**: The added lookup must not expose municipality information to unauthorized users or disrupt existing workflows.

**Independent Test**: Exercise registration and UUID retrieval using existing permissions, then attempt code-based retrieval without valid authentication and with an authenticated user lacking both permitted roles.

**Acceptance Scenarios**:

1. **Given** a user without valid authentication, **When** they attempt retrieval by code, **Then** access is denied and no municipality details are disclosed.
2. **Given** an authenticated user without the ADMIN or READER role, **When** they attempt retrieval by code, **Then** access is denied and no municipality details are disclosed.
3. **Given** existing registration and UUID-based retrieval workflows, **When** users perform them after this feature is introduced, **Then** their existing validation, permissions, and outcomes remain unchanged.
4. **Given** existing municipality records, **When** code-based retrieval succeeds or fails, **Then** those records remain unchanged.
5. **Given** the existing feature scope, **When** the new lookup is introduced, **Then** it adds no municipality updates, deletion, listing, pagination, or user management.

### Edge Cases

- Codes containing fewer than 6 or more than 10 ASCII letters or digits after the existing trimming step are invalid.
- Codes containing punctuation, internal whitespace, or non-ASCII letters are invalid.
- An encoded code value that is empty or becomes whitespace-only is invalid rather than unknown.
- A truly absent `{code}` path segment does not reach the code-based lookup because the path parameter is required; it follows the existing one-segment UUID route.
- `GET /api/v1/municipalities/by-code` matches the existing UUID route as `GET /api/v1/municipalities/{id}`, where `by-code` is an invalid UUID, and therefore returns HTTP 400 with error code `INVALID_MUNICIPALITY_ID`.
- Lowercase and uppercase forms and accepted surrounding whitespace identify the same registered code.
- A syntactically valid code that does not match a registered municipality produces a not-found outcome.
- Code-based retrieval must not create or modify a municipality, including when a lookup fails.
- Authentication and authorization remain effective for both existing and unknown codes.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST allow authenticated ADMIN and READER users to retrieve any existing municipality by its unique business code without providing its UUID.
- **FR-002**: The system MUST apply the existing municipality code validation and normalization rules to code-based retrieval: trim using the existing rules, accept 6–10 ASCII letters or digits, and normalize letters to uppercase.
- **FR-003**: The system MUST match codes according to their normalized value, including equivalent letter case and accepted surrounding whitespace.
- **FR-004**: A successful code-based retrieval MUST return the same municipality UUID, normalized code, and name as retrieval of that municipality by UUID.
- **FR-005**: The system MUST expose code-based retrieval at `GET /api/v1/municipalities/by-code/{code}` with `{code}` as a required path parameter.
- **FR-006**: The system MUST return HTTP 400 with error code `INVALID_MUNICIPALITY_CODE` when the route receives a code that violates the existing validation rules.
- **FR-007**: The system MUST return HTTP 404 with error code `MUNICIPALITY_NOT_FOUND` when the route receives a valid normalized code that does not belong to a registered municipality.
- **FR-008**: Invalid-code and unknown-code outcomes MUST use the existing error response conventions, so callers can distinguish them by status and error code.
- **FR-009**: `GET /api/v1/municipalities/by-code` MUST preserve the existing UUID route behavior, interpret `by-code` as an invalid UUID, and return HTTP 400 with error code `INVALID_MUNICIPALITY_ID`; it MUST NOT be treated as a valid unknown municipality code.
- **FR-010**: The system MUST deny code-based retrieval to users without valid authentication and to authenticated users lacking both ADMIN and READER roles, without disclosing municipality details.
- **FR-011**: Code-based retrieval MUST NOT create, change, or delete municipality records.
- **FR-012**: Existing municipality registration and UUID-based retrieval MUST retain their current validation, authorization, response contract, and outcomes, including valid UUID retrieval and existing invalid-UUID behavior.
- **FR-013**: The feature MUST NOT introduce municipality updates, deletion, listing, pagination, or user management.
- **FR-014**: A complete two-segment code route ending in a value MUST be distinguishable from the existing one-segment UUID route so that a normal lookup by code is not interpreted as a UUID.
- **FR-015**: The system MUST reuse the existing ADMIN/READER authorization rules and must not broaden municipality access.

### Key Entities

- **Municipality**: An existing record with an immutable UUID, unique normalized business code, and name.
- **Authorized user**: An authenticated ADMIN or READER who can retrieve any municipality; existing registration permissions remain unchanged.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In all acceptance cases for both ADMIN and READER, lookup of a registered code returns the same UUID, code, and name as lookup by UUID.
- **SC-002**: All tested equivalent code forms accepted by the existing rules, including lowercase and accepted surrounding whitespace, find the same municipality.
- **SC-003**: All tested invalid-code cases, including lengths 5 and 11, internal whitespace, punctuation, and non-ASCII letters, return HTTP 400 with `INVALID_MUNICIPALITY_CODE`; all tested valid but unregistered codes return HTTP 404 with `MUNICIPALITY_NOT_FOUND`.
- **SC-004**: All tested unauthenticated and unauthorized code-based retrieval attempts are denied without municipality details being disclosed.
- **SC-005**: All existing registration and UUID-based retrieval acceptance cases continue to pass, including the existing invalid-UUID outcome, and all tested code lookups leave municipality records unchanged.
- **SC-006**: Requests with a complete code path are handled by the code route rather than the UUID route, and the approved missing-code behavior is applied consistently.

## Assumptions

- The existing authentication, role definitions, code rules, and municipality records are available and remain authoritative.
- Every authenticated ADMIN or READER can retrieve any municipality; there are no municipality-specific visibility restrictions.
- Invalid and unknown codes are distinguished externally by the approved status and error-code pairs.
- A code path value that is present but empty or whitespace-only is invalid when it reaches code validation. A truly missing path segment follows the existing UUID route and is not a code-validation case.
- `/api/v1/municipalities/by-code` is intentionally interpreted by the existing UUID route, where `by-code` is not a valid UUID.
- This feature adds no new registration, modification, deletion, listing, or user-management capability.

No feature-level ambiguity remains. HTTP error-body detail text, authentication failures, and role-denial behavior are governed by the existing error and security conventions and do not require a new business decision.
