# City Management API

## Project and learning context

This experimental Java REST API manages municipalities and explores AI-augmented software engineering through a structured, governance-driven process. The learning branch builds on the principles of an AI Engineering Starter Kit while adopting GitHub Spec Kit for specification, planning, task decomposition, implementation, and analysis. Its focus is architectural consistency, security, traceability, code quality, and human oversight; it is an educational experiment, not a production deployment platform.

The engineering objectives include context engineering, spec-driven development, AI-assisted planning and implementation, controlled specification evolution, human-in-the-loop governance, and evaluation of AI-assisted engineering practices.

## Implemented API

- Register a municipality with an ADMIN JWT (`POST /api/v1/municipalities`).
- Retrieve a municipality by UUID with an ADMIN or READER JWT (`GET /api/v1/municipalities/{id}`).
- Validate and normalize municipality codes, persist with PostgreSQL constraints and Flyway migrations, and return sanitized RFC 9457 errors.
- Verify RS256 JWTs against an externally configured public key, issuer, and audience. Authorization is stateless and deny-by-default.

Municipality listing, pagination, update, deletion, user management, and token issuance are not provided.

## Technology and architecture

| Area | Technology |
|---|---|
| Language and framework | Java 21, Spring Boot 4.2.0 |
| Build | Maven Wrapper |
| Persistence | Spring Data JPA, PostgreSQL, Flyway |
| Security | Spring Security OAuth2 Resource Server, RS256 JWT |
| Testing | JUnit Jupiter, Spring MVC/security tests, Testcontainers PostgreSQL |
| Architecture | Modular monolith, package by feature, layered responsibilities |

Municipality API, application, domain, and persistence code is grouped under the `municipality` feature. Cross-cutting security and shared API error handling are organized in root-level packages. The approved API contract is [OpenAPI](specs/001-municipality-registration-retrieval/contracts/openapi.yaml).

## Phase A and Phase B

Phase A is local application development and verification using a developer-generated RSA key pair and signed JWTs. It requires neither OIDC discovery nor a running identity provider. Phase B is deferred and includes deployment, CI/CD, cloud infrastructure, production key management, and real identity-provider integration.

## Local development

### Prerequisites

- Java 21.
- Docker with permission to run containers.
- OpenSSL and Python 3 for local key and token generation.
- `curl` for the HTTP examples.

The Maven Wrapper is included; a separate Maven installation is not needed.

### Start local PostgreSQL

Choose a local-only password and use the same value for the database container and application:

```bash
export DATABASE_USERNAME=city_management
export DATABASE_PASSWORD='<replace-with-a-local-password>'

docker run --detach \
  --name city-management-postgres \
  --publish 127.0.0.1:5432:5432 \
  --env POSTGRES_DB=city_management \
  --env POSTGRES_USER="$DATABASE_USERNAME" \
  --env POSTGRES_PASSWORD="$DATABASE_PASSWORD" \
  postgres:17
```

Wait for PostgreSQL to accept connections:

```bash
until docker exec city-management-postgres \
  pg_isready --username="$DATABASE_USERNAME" --dbname=city_management
do
  sleep 1
done
```

Port `5432` must be available on the host. The application defaults to `jdbc:postgresql://localhost:5432/city_management`.

### Generate a local RSA key pair and ADMIN/READER tokens

Run these commands in a terminal from the repository root. They create private key material and short-lived tokens in a restricted temporary directory outside the repository. The Python script uses only the standard library; OpenSSL performs the RS256 signature. Do not copy the private key or generated tokens into the repository or share them.

```bash
umask 077
export JWT_TMP_DIR="$(mktemp -d "${TMPDIR:-/tmp}/city-management-api.XXXXXX")"
export SECURITY_JWT_ISSUER=local-development
export SECURITY_JWT_AUDIENCE=city-management-api

openssl genpkey -algorithm RSA \
  -pkeyopt rsa_keygen_bits:2048 \
  -out "$JWT_TMP_DIR/private.pem"
openssl pkey -in "$JWT_TMP_DIR/private.pem" \
  -pubout -out "$JWT_TMP_DIR/public.pem"

python3 - "$JWT_TMP_DIR" "$SECURITY_JWT_ISSUER" "$SECURITY_JWT_AUDIENCE" <<'PY'
import base64
import json
import subprocess
import sys
import time
from pathlib import Path

directory = Path(sys.argv[1])
issuer, audience = sys.argv[2:]

def encode(value):
    return base64.urlsafe_b64encode(value).rstrip(b"=").decode("ascii")

now = int(time.time())
header = encode(json.dumps({"alg": "RS256", "typ": "JWT"}, separators=(",", ":")).encode())
for role in ("ADMIN", "READER"):
    claims = {
        "iss": issuer,
        "aud": audience,
        "sub": f"local-{role.lower()}",
        "iat": now,
        "exp": now + 900,
        "roles": [role],
    }
    payload = encode(json.dumps(claims, separators=(",", ":")).encode())
    signing_input = f"{header}.{payload}".encode("ascii")
    signature = subprocess.run(
        ["openssl", "dgst", "-sha256", "-sign", str(directory / "private.pem")],
        input=signing_input,
        stdout=subprocess.PIPE,
        check=True,
    ).stdout
    token = f"{signing_input.decode('ascii')}.{encode(signature)}"
    token_file = directory / f"{role.lower()}.jwt"
    token_file.write_text(token + "\n", encoding="ascii")
    token_file.chmod(0o600)

print(f"Local key and token files are in: {directory}")
PY

export SECURITY_JWT_PUBLIC_KEY="$(cat "$JWT_TMP_DIR/public.pem")"
```

The generated tokens expire after 15 minutes. Keep this terminal environment for application startup. The directory path is printed so it can also be assigned to `JWT_TMP_DIR` in a separate terminal for the HTTP examples.

### Application configuration and startup

The application reads these environment variables (the PostgreSQL URL and username have the defaults shown):

| Environment variable | Purpose |
|---|---|
| `DATABASE_URL` | PostgreSQL JDBC URL; default `jdbc:postgresql://localhost:5432/city_management` |
| `DATABASE_USERNAME` | PostgreSQL username; default `city_management` |
| `DATABASE_PASSWORD` | PostgreSQL password; set it to the local container password |
| `SECURITY_JWT_PUBLIC_KEY` | PEM-encoded RSA public key matching the local signing key |
| `SECURITY_JWT_ISSUER` | Expected JWT `iss` claim |
| `SECURITY_JWT_AUDIENCE` | Expected JWT `aud` claim |

In the terminal where the key pair was generated, set the database URL and start the application:

```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/city_management
export SERVER_ADDRESS=127.0.0.1
./mvnw spring-boot:run
```

The public key, issuer, and audience must remain set in that shell. Spring runs Flyway migrations on startup.

### Sample requests

In another terminal, set `JWT_TMP_DIR` to the temporary directory path printed by the key-generation commands. Submit a municipality with the ADMIN token:

```bash
curl -i \
  -X POST http://localhost:8080/api/v1/municipalities \
  -H "Authorization: Bearer $(cat "$JWT_TMP_DIR/admin.jwt")" \
  -H 'Content-Type: application/json' \
  --data '{"code":"  ab1234 ","name":"  Sainte-Marie  "}'
```

Expected: `201 Created`, a `Location` header containing the generated UUID, and a JSON body containing that UUID, normalized code `AB1234`, and trimmed name `Sainte-Marie`.

Use the UUID from the response to retrieve the municipality with a READER token:

```bash
curl -i \
  "http://localhost:8080/api/v1/municipalities/<UUID_FROM_POST>" \
  -H "Authorization: Bearer $(cat "$JWT_TMP_DIR/reader.jwt")"
```

Expected: `200 OK` with the same `id`, `code`, and `name`. See the [quickstart](specs/001-municipality-registration-retrieval/quickstart.md) for additional API/security outcomes.

### Automated tests

Run the automated suite from the repository root:

```bash
./mvnw clean test
```

Docker must be available for PostgreSQL Testcontainers integration tests.

### Cleanup

Stop the foreground application with Ctrl+C. Remove the local PostgreSQL container and the temporary private key, public key, and tokens:

```bash
docker rm --force city-management-postgres
rm -f "$JWT_TMP_DIR/private.pem" "$JWT_TMP_DIR/public.pem" \
  "$JWT_TMP_DIR/admin.jwt" "$JWT_TMP_DIR/reader.jwt"
rmdir "$JWT_TMP_DIR"
unset SECURITY_JWT_PUBLIC_KEY SECURITY_JWT_ISSUER SECURITY_JWT_AUDIENCE
unset DATABASE_URL DATABASE_USERNAME DATABASE_PASSWORD JWT_TMP_DIR SERVER_ADDRESS
```

## Spec Kit development approach

Feature work follows the repository's Spec Kit workflow: specify requirements, clarify unresolved decisions, plan the technical approach, decompose approved work into tasks, analyze artifacts for consistency, and implement only approved tasks. Specifications, plans, task dependencies, the project constitution, and human approval gates guide changes. This process carries forward the learning branch's emphasis on traceability and controlled evolution while using an established spec-driven workflow.

## Lessons and limitations

The experiment emphasizes that persistent context and acceptance criteria reduce ambiguity; explicit dependencies and approval gates improve execution control; and AI-generated tests and reviews require independent verification. Prompt-based guardrails complement, but do not replace, technical security controls.

This branch remains an educational and comparative engineering experiment, not a production-ready AI development platform. Phase B deployment and external identity-provider integration remain deferred.
