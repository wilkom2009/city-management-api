# Feature Specification: Municipality Registration and Retrieval

**Feature Branch**: `learning/spec-kit-from-scratch`

**Created**: 2026-12-15

**Status**: Approved

**Input**: User description: "Enable municipality registration and retrieval. ADMIN users can register and retrieve municipalities; READER users can only retrieve them. Codes are user-provided, trimmed, uppercase-normalized, 6–10 ASCII alphanumeric characters, and unique regardless of case, including concurrent registrations. Names are mandatory, 2–150 characters, accept letters, accents, spaces, apostrophes and hyphens, are trimmed without changing case, and need not be unique. Each municipality has a system-generated immutable identifier. Exclude updates, deletion, listing, pagination and internal user management. Define measurable acceptance criteria and identify unresolved business requirements."

## Clarifications

### Session 2026-12-15

- Q: Which authentication and authorization capability must provide the ADMIN and READER identities for this API? → A: A signed JWT bearer-token integration.
- Q: Should municipalities have any access restrictions beyond the ADMIN and READER role rules? → A: No municipality-specific restrictions.
- Q: What external representation should municipalities use for their system-generated identifier? → A: UUID.
- Q: Where will the API obtain the authority and signing information needed to validate signed JWT bearer tokens? → A: For Phase A, use a locally generated RS256 key pair and externally configured verification settings; defer real identity-provider integration to Phase B.
- Q: How should the API determine whether a signed JWT belongs to an ADMIN or READER? → A: A `roles` array containing exact ADMIN or READER values.
- Q: What is the initial public API version? → A: `/api/v1`; compatibility and deprecation policy is deferred.
- Q: How must municipality names be validated and preserved? → A: Trim to 2–150 Unicode code points, accept Unicode letters, U+0020 spaces, ASCII apostrophes and ASCII hyphens, preserve letter case, apply no additional Unicode normalization, and reject decomposed combining marks, curly apostrophes and non-ASCII dash variants.

### Approved scope refinement

- **Phase A**: Complete application development and end-to-end local verification. Use locally generated RS256-signed JWTs. Externalize the verification public key, issuer, and audience. Validate signature, issuer, audience, and expiration with 60 seconds of clock skew. Map exact `ADMIN` and `READER` values in the `roles` claim to `ROLE_ADMIN` and `ROLE_READER`. Keep authentication stateless and authorization deny-by-default. Support automated tests and local API verification. Never commit private keys or credentials. Do not expose a token-generation API and do not require OIDC discovery or a running identity provider for local development.
- **Phase B (deferred)**: Deployment, CI/CD, cloud infrastructure, production key management, and real identity-provider integration, including OIDC discovery and provider-specific operation.

## User Scenarios & Testing _(mandatory)_

### User Story 1 - Register a municipality (Priority: P1)

An ADMIN registers a municipality by providing its code and name. The system validates and normalizes those values, assigns an identifier, and makes the municipality available for retrieval.

**Why this priority**: Registration creates the municipality records needed for the retrieval journey.

**Independent Test**: Submit valid and invalid registration details as an ADMIN and verify the resulting record or validation outcome without relying on any other new feature.

**Acceptance Scenarios**:

1. **Given** an ADMIN and a code not already registered, **When** they submit a valid code and name, **Then** one municipality is registered with a system-generated identifier, an uppercase trimmed code, and a trimmed name whose letter case is preserved.
2. **Given** a code with surrounding whitespace and lowercase letters, **When** an ADMIN registers it with a valid name, **Then** the stored code has no surrounding whitespace and is uppercase.
3. **Given** a code that is already registered, **When** an ADMIN submits the same code in any letter case, **Then** registration is rejected as a duplicate and no second municipality is created.
4. **Given** two or more ADMIN registration attempts for codes equivalent after trimming and uppercase normalization, **When** those attempts occur concurrently, **Then** at most one municipality is created and all other attempts are rejected as duplicates.
5. **Given** invalid code or name input, **When** an ADMIN submits it, **Then** registration is rejected and the outcome identifies the invalid field or fields.
6. **Given** two municipalities with different codes and the same valid name, **When** an ADMIN registers both, **Then** both registrations are accepted and have distinct identifiers.

---

### User Story 2 - Retrieve a municipality (Priority: P2)

An ADMIN or READER retrieves a municipality by its identifier. The returned municipality includes its identifier, code, and name.

**Why this priority**: Retrieval lets authorized staff verify and use registered municipality information.

**Independent Test**: Retrieve a known municipality separately as an ADMIN and as a READER, then try an unknown identifier and an unauthorized role.

**Acceptance Scenarios**:

1. **Given** an existing municipality, **When** an ADMIN retrieves it by its identifier, **Then** the system returns the municipality's identifier, normalized code, and name.
2. **Given** an existing municipality, **When** a READER retrieves it by its identifier, **Then** the same municipality details are returned.
3. **Given** an identifier that does not belong to a municipality, **When** an ADMIN or READER requests it, **Then** the system reports that no municipality was found.
4. **Given** a user without the ADMIN or READER role, **When** they attempt registration or retrieval, **Then** the action is denied and no municipality data is disclosed.

### Edge Cases

- Codes containing fewer than 6 or more than 10 ASCII alphanumeric characters after trimming are rejected.
- Codes containing non-ASCII letters, punctuation, or internal whitespace are rejected.
- A name that is empty after trimming, shorter than 2 characters, or longer than 150 characters is rejected.
- Names containing digits or punctuation other than Unicode letters, U+0020 spaces, ASCII apostrophes (`'`), or ASCII hyphen-minus characters (`-`) are rejected.
- Decomposed combining marks, curly apostrophes (`'`), and non-ASCII dash variants are rejected.
- Accented letters in names remain intact, and trimming does not alter the name's letter case.
- A generated identifier is unique among registered municipalities and does not change during the municipality's lifetime.
- Competing registrations whose codes become equal after normalization cannot create duplicate municipalities.

## Requirements _(mandatory)_

### Functional Requirements

- **FR-001**: The system MUST allow ADMIN users to register a municipality by providing a code and a name.
- **FR-002**: The system MUST trim surrounding whitespace from a submitted code, normalize the remaining code to uppercase, and accept it only when it contains 6–10 ASCII letters or digits.
- **FR-003**: The system MUST treat codes as unique without regard to letter case or surrounding whitespace.
- **FR-004**: The system MUST ensure uniqueness when equivalent registration attempts occur concurrently; no more than one municipality may be registered for an equivalent code.
- **FR-005**: The system MUST require a municipality name, trim its surrounding whitespace, and preserve its letter case.
- **FR-006**: After trimming, a municipality name MUST contain 2–150 Unicode code points and use only Unicode letters, U+0020 spaces, ASCII apostrophes (`'`), and ASCII hyphen-minus characters (`-`). The name MUST preserve letter case, receive no additional Unicode normalization, and reject decomposed combining marks, curly apostrophes, and non-ASCII dash variants.
- **FR-007**: The system MUST allow different municipalities to have the same name when their codes are unique.
- **FR-008**: The system MUST assign each registered municipality a system-generated UUID that is unique and immutable.
- **FR-009**: The system MUST allow ADMIN and READER users to retrieve a municipality by its identifier and return its identifier, code, and name.
- **FR-010**: The system MUST deny municipality registration to users without the ADMIN role.
- **FR-011**: The system MUST deny municipality retrieval to users without the ADMIN or READER role.
- **FR-012**: The system MUST report invalid input, duplicate codes, and unknown identifiers as unsuccessful outcomes without creating a municipality.
- **FR-013**: The feature MUST NOT provide municipality updates, deletion, listing, pagination, or internal user management.
- **FR-014**: The system MUST authenticate ADMIN and READER identities through signed JWT bearer tokens and MUST authorize roles from a `roles` array containing ADMIN or READER.
- **FR-015**: The system MUST allow every authenticated ADMIN or READER to retrieve every registered municipality without municipality-specific assignment or visibility restrictions.
- **FR-016**: During Phase A, the system MUST validate locally signed RS256 JWTs using an externally configured verification public key, issuer, and audience, and MUST validate signature, issuer, audience, and expiration with 60 seconds of clock skew.
- **FR-017**: During Phase A, the system MUST map exact `ADMIN` and `READER` values in the JWT `roles` array to `ROLE_ADMIN` and `ROLE_READER`; missing, malformed, or unrecognized roles MUST NOT grant access.
- **FR-018**: Phase A MUST support automated security tests and local API verification without OIDC discovery or a running identity provider. The system MUST NOT expose a token-generation API, and private keys and credentials MUST NOT be committed.

### Key Entities

- **Municipality**: A registered municipality, identified by a system-generated immutable UUID and containing a unique normalized code and a required name. Names may be shared by multiple municipalities.
- **Authorized user**: A user whose assigned role controls access to municipality functions. ADMIN users can register and retrieve; READER users can retrieve only.

## Success Criteria _(mandatory)_

### Measurable Outcomes

- **SC-001**: All valid registration test cases produce a municipality whose code is trimmed and uppercase and whose name is trimmed with its original letter case preserved.
- **SC-002**: All invalid code and name boundary cases are rejected, including code lengths 5 and 11, and trimmed name lengths 1 and 151.
- **SC-003**: In any concurrent registration batch containing at least two codes equivalent after normalization, exactly one municipality is created for that code and every competing duplicate is rejected.
- **SC-004**: 100% of authorized retrieval tests for existing identifiers return the correct identifier, code, and name; 100% of unknown-identifier tests report no municipality found.
- **SC-005**: 100% of authorization tests permit ADMIN registration and ADMIN/READER retrieval while denying registration to READER and denying both actions to users without either role.
- **SC-006**: Automated security tests accept correctly signed RS256 tokens with the configured issuer and audience through the 60-second expiration-skew allowance, and reject invalid signatures, issuer, audience, and tokens beyond that allowance.
- **SC-007**: Local end-to-end verification succeeds without OIDC discovery or a running identity provider; no private key, credential, or token-generation API is present in the application deliverable.

## Assumptions

- Phase A uses locally generated RS256-signed JWTs and externally configured verification public key, issuer, and audience. The `roles` claim contains exact `ADMIN` or `READER` values. Phase B defers real identity-provider integration, deployment, CI/CD, cloud infrastructure, and production key management. This feature does not create or manage users.
- Any ADMIN or READER may retrieve any registered municipality; no municipality-level visibility restrictions are required.
- Names are measured in Unicode code points after trimming. No Unicode normalization is applied.
- The identifier is an opaque system-generated UUID.
