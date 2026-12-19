# Infoveri Backend

Spring Boot 4 backend for Infoveri, a secure document management system for legal and investigation
documents (cases, evidence, versions, approvals, audit trail and encrypted storage).

- Java 21 target, Maven wrapper (`mvnw.cmd` / `mvnw`)
- Spring Boot 4.2.0, Spring Security 7, Spring Data JPA / Hibernate 7, PostgreSQL (Supabase)
- JJWT 0.12.x (HS256), springdoc-openapi 3.3.0, Apache Tika 2.9.x
- The database schema already exists in Supabase. Hibernate runs with `ddl-auto=validate`; Flyway is
  disabled and the application never creates or alters tables, types, triggers or functions.
- The canonical HTTP contract is [`../docs/API_CONTRACT.md`](../docs/API_CONTRACT.md). The application
  serves the endpoints under the `/api` prefix.

## Prerequisites

- JDK 21 or newer.
- A Supabase Postgres database with the pre-created Infoveri schema and the `documents` storage bucket
  (run `sql/storage_bucket_encrypted_files.sql` once in the Supabase SQL editor if you have not already).
- A local `D:\Infoveri\.env` file for development. It is git-ignored; never commit real values. Copy
  `../.env.example` and fill in the blanks. The backend imports `../.env` automatically when started
  from `D:\Infoveri\backend` (`spring.config.import=optional:file:../.env[.properties]`).

## Environment variables

All configuration uses environment variables only; no secrets belong in code, tests, logs or this
document. Variable names and their purposes are listed in `../.env.example`.

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` locally, `prod` in Kubernetes |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Supabase Postgres session-pooler connection |
| `SUPABASE_URL`, `SUPABASE_SECRET_KEY`, `SUPABASE_BUCKET` | Storage REST API (backend uses only the secret key) |
| `JWT_SECRET` | HS256 signing key, base64, at least 32 decoded bytes |
| `FILE_ENCRYPTION_ACTIVE_KEY_ID` | id of the master key used for new files, for example `k1` |
| `FILE_ENCRYPTION_KEY_<ID>` | one variable per key, base64 of exactly 32 random bytes, for example `FILE_ENCRYPTION_KEY_K1` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | first-run admin bootstrap only; leave unset once an admin exists |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM` | SMTP email delivery (optional in dev) |
| `APP_FRONTEND_URL`, `APP_CORS_ALLOWED_ORIGINS` | links in emails and allowed browser origins |
| `APP_LEGAL_TERMS_VERSION`, `APP_LEGAL_PRIVACY_VERSION` | current versions of the legal documents, for example `1.0` |

`FILE_ENCRYPTION_KEY_<ID>` is looked up by the active/requested key id (for example active id `k1`
reads `FILE_ENCRYPTION_KEY_K1`). In the `prod` profile `StartupSecretValidator` fails startup if a
required value is missing or malformed (short/non-base64 JWT secret, missing or wrong-size encryption
key, missing URLs or legal versions); value contents are never logged.

## Running

From `D:\Infoveri\backend`:

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

On Linux/macOS use `./mvnw` instead of `.\mvnw.cmd`.

Default URLs (see `src/main/resources/application.properties`):

- API base: `http://localhost:8080/api`
- Health/readiness/liveness: `http://localhost:8080/actuator/health` (public); `/actuator/health/liveness` and `/actuator/health/readiness` probes are enabled.
- Actuator `info` and `prometheus` require an ADMIN token; every actuator endpoint other than health is secured.
- Swagger UI: `http://localhost:8080/swagger-ui.html` (dev only by default).

Profiles:

- `dev` (`application-dev.properties`): verbose SQL/security logging, Swagger enabled, CORS for
  `http://localhost:5173`, and email links are logged to the console instead of sent
  (`app.mail.log-only=true`).
- `prod` (`application-prod.properties`): minimal logging, Swagger disabled
  (`app.swagger.enabled=false`), real SMTP sending (`app.mail.log-only=false`), strict secret
  validation.

## Creating the first admin and logging in

On startup, if the `users` table is empty and both `ADMIN_EMAIL` and `ADMIN_PASSWORD` are set, the
backend creates an ACTIVE `ADMIN` account. Once any user exists the bootstrap is inactive, so leave
those variables unset in normal operation.

Obtain a JWT with:

```powershell
$body = @{ identifier = "<admin email or badge id>"; password = "<password>" } | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
          -ContentType 'application/json' -Body $body
$login.token
```

`POST /api/auth/login` accepts an email or badge ID. Failed logins are counted and the account is locked
for 15 minutes after 5 failures. Disabled and still-invited accounts are rejected. The response includes
`token`, `expiresAt`, the user summary and `legalAccepted`.

New users invited through `POST /api/users` receive an invite/set-password link built from
`APP_FRONTEND_URL` (`<frontend>/reset-password?token=...`). Reset tokens are random, only their SHA-256
hash is stored, expire after 30 minutes and are single-use. `POST /api/auth/forgot-password` always
returns 204 (it never reveals whether an email exists) and sends the reset link to the user's email; in
the `dev` profile the link is written to the application log instead.

## Calling the API from Swagger UI

Swagger UI and the OpenAPI document are exposed at `/swagger-ui.html` and `/v3/api-docs` when
`app.swagger.enabled=true` (default in `dev`; disabled in `prod`). They are restricted to the `ADMIN`
role, so the request must carry `Authorization: Bearer <ADMIN JWT>`:

1. Log in as an admin with `POST /api/auth/login` (Swagger UI itself is ADMIN-protected, so use `curl`,
   PowerShell or a browser header extension that adds the `Authorization: Bearer <token>` header for
   `http://localhost:8080` while the Swagger page loads).
2. Open `http://localhost:8080/swagger-ui.html`.
3. Click **Authorize**, choose the `bearerAuth` (HTTP bearer, JWT) scheme and paste only the token value
   (without `Bearer `). The OpenAPI document declares this scheme globally, so every protected endpoint
   shows the lock icon.
4. Call endpoints from the UI. Responses/errors carry the `X-Request-Id` correlation header.

Set `app.swagger.enabled=false` (or use the `prod` profile) to disable the OpenAPI document and Swagger
UI entirely; requests to those paths then return 404.

## Email, rate limiting, correlation IDs and scheduled jobs

- **Email:** `spring-boot-starter-mail` sends multipart text + HTML messages using the templates in
  `src/main/resources/templates/email/` (`invite.txt/.html`, `password-reset.txt/.html`). The sender is
  `MAIL_FROM`, falling back to `SMTP_USERNAME`. SMTP is not part of the health check; if mail delivery
  fails the operation still succeeds, the failure is logged without recipient addresses or tokens, and
  the audit entry records `delivery: "failed"`.
- **Rate limits:** `POST /api/auth/login`, `/api/auth/forgot-password` and `/api/auth/reset-password` are
  limited per IP and per identifier (normalized email/badge for login, email for forgot-password,
  SHA-256 of the token for reset-password) behind the `RateLimiter` interface
  (`InMemoryRateLimiter` implementation; swap in a Redis-backed implementation later without touching
  controllers). Limits are 20/min per IP and 10/min per identifier for login, 10/15 min per IP and
  5/15 min per identifier for forgot-password, and 20/15 min per IP and 10/15 min per identifier for
  reset-password. Exceeding a limit returns `429 Too Many Requests`, a `Retry-After` header (seconds)
  and error code `RATE_LIMIT_EXCEEDED`.
- **Correlation ID:** `CorrelationIdFilter` runs before Spring Security. It reuses a safe incoming
  `X-Request-Id` (1-64 chars of letters, digits, `.`, `_`, `-`) or generates a UUID, puts it in the SLF4J
  MDC (`X-Request-Id`, shown in every log line via `logging.pattern.level`), returns it in the
  `X-Request-Id` response header and includes `requestId` in JSON error bodies (including errors written
  by security filters). Application logs never include passwords, JWTs, encryption keys, tokens or
  personal data beyond what is strictly needed; dev-only email logging prints the recovery/invite link
  as required.
- **Scheduled share-expiry notices:** `ShareExpiryNotificationJob` runs every hour (first run one
  minute after startup) and creates one in-app `SHARE_EXPIRING` notification for each active share
  expiring within the next 24 hours, with a message naming the document. A share is notified at most
  once per share lifetime. Intervals are configurable with `app.jobs.share-expiry.fixed-delay-ms` and
  `app.jobs.share-expiry.initial-delay-ms`.

## File encryption and storage

Every uploaded file is encrypted in the application with the **IVE1** envelope format before it is sent
to the private Supabase bucket, so the bucket only ever holds unreadable `.ive` data.

- **Algorithm:** AES-256-GCM. A fresh random 256-bit data key (DEK) is generated per file version with
  `SecureRandom`; the DEK is wrapped with the active master key (KEK) using AAD
  `"IVE1-wrap|" + storagePath`. Plaintext is split into 1 MiB chunks; each chunk uses the file nonce
  prefix plus the chunk index, and AAD binds the header hash, chunk index and final-chunk flag. Any
  tampering, truncation or reorder fails authentication and aborts the download/verification.
- **Object name:** `{caseId}/{documentId}/v{versionNo}.ive` — opaque ids and version only; the original
  file name, title and type never appear in the storage path. They stay in `document_versions` in the
  database.
- **Allowed uploads:** PDF, JPEG, PNG, TXT, DOC and DOCX only. The real type is verified with Apache
  Tika on the plaintext, not just the extension or client content type. Limits:
  `spring.servlet.multipart.max-file-size=50MB` and `max-request-size=55MB`.
- **Search text and SECRET documents:** at upload time text is extracted with Tika into
  `extracted_text` for full-text search **except for SECRET documents**, which are deliberately not
  indexed by content; they remain searchable only by title and tags.
- **Integrity:** `sha256` and `size_bytes` in `document_versions` describe the original plaintext.
  Download streams decryption and verifies each chunk before releasing plaintext; integrity
  verification decrypts the whole object and compares the recomputed SHA-256 with the stored value.

### Generating a master key

Each `FILE_ENCRYPTION_KEY_<ID>` must be base64 of exactly 32 cryptographically random bytes.

```bash
openssl rand -base64 32
```

PowerShell (development convenience only — prefer `openssl` or a CSPRNG):

```powershell
# Windows PowerShell 5.1 (.NET Framework)
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

The prompt's `[Convert]::ToBase64String((1..32 | % { Get-Random -Maximum 256 }))` is acceptable only
for local development and should not be used for real data.

Set the key as `FILE_ENCRYPTION_KEY_K1=<base64>` and `FILE_ENCRYPTION_ACTIVE_KEY_ID=k1`. Never put keys in
code, logs, tests, the README or Git.

### Key rotation

1. Generate a new 32-byte key and add it as a new variable, for example `FILE_ENCRYPTION_KEY_K2=<base64>`,
   keeping `FILE_ENCRYPTION_KEY_K1` configured.
2. Change `FILE_ENCRYPTION_ACTIVE_KEY_ID` to `k2` and restart. New file versions are encrypted under
   `k2`; existing `k1` files stay readable because the key id is stored in each file's IVE1 header.
3. Keep every old key for as long as any file encrypted with it exists. Never reuse a key id for a
   different key value.

> **Warning:** losing every copy of a master key makes all files encrypted with that key **permanently
> unrecoverable**. There is no backdoor or recovery mechanism. Keep an offline backup of each key outside
> Git.

Supabase also encrypts stored objects at rest, but application-layer encryption is a second, independent
layer: someone with full access to the bucket, its backups or the service key still sees only encrypted
`.ive` objects.

## Tests

```powershell
.\mvnw.cmd clean verify
```

The suite includes unit and controller tests for: `AccessPolicy` role/classification/share rules, SHA-256
and storage-path logic, JWT creation/validation, signature verification, login (success, bad credentials,
lockout, disabled/invited, rate limiting), case-access denial, request correlation IDs, email templates
and delivery modes, file encryption (round trips for empty/1 byte/1 MiB/1 MiB + 1/10 MB, tampering of
every header/chunk byte, truncation, reordered chunks, swapped storage path, wrong key, unknown key id
and key rotation), document upload/download persistence, shares, comments, approvals, legal holds,
retention policies, notifications, search, audit and reports, and the share-expiry job. Tests use
mocked repositories/services and an H2 database for the Spring context test; no real Supabase or SMTP
connection is needed.

## Project layout

```
src/main/java/com/legaldms/dmsbackend/
  config/       Spring configuration (security, CORS, OpenAPI, bootstrap, startup secret validation)
  crypto/       IVE1 envelope encryption, KeyProvider / EnvKeyProvider
  domain/       JPA entities and enums matching the existing schema
  repository/   Spring Data repositories and native queries
  security/     JWT service/filter, AccessPolicy, legal gate, correlation ID, rate limiter
  service/      Business logic (users, cases, documents, shares, approvals, audit, email, jobs)
  storage/      Supabase REST storage client and storage path helpers
  web/          REST controllers, DTO records, exception handling and security error writer
src/main/resources/
  application*.properties
  templates/email/
src/test/java/  Unit and controller tests
```
