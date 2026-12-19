# Infoveri

Infoveri is a secure document management web application for legal and investigation documents: cases, documents with versions, approvals, audit trail, legal hold, and retention policies.

- **Frontend:** React (Vite) single-page app. Talks only to the backend API over `/api`; never to Supabase directly.
- **Backend:** Spring Boot 4.x REST API under `/api` with JWT login. Uses Supabase Postgres (through the session pooler) and a private Supabase Storage bucket. Files are encrypted by the backend (AES-256-GCM, envelope encryption with keys from environment variables) before being stored under opaque names.
- **Database:** Supabase Postgres (existing schema; managed externally, not by this repo).
- **Deployment target:** AWS EKS (namespace `webapps`), Docker images, Jenkins pipeline (backend only), frontend deployed manually.

## Folder map

```
D:\Infoveri\
  backend\        Spring Boot 4.x Java backend (Maven wrapper), com.legaldms.dmsbackend
  frontend\       React (Vite) app
  docs\           DESIGN.md, API_CONTRACT.md, DEPLOYMENT.md
  legal\          TERMS_AND_CONDITIONS.md, PRIVACY_POLICY.md (do not edit)
  prompts\        build prompts (do not edit)
  sql\            SQL files (do not edit)
  deploy\         Dockerfiles, Kustomize manifests, Jenkinsfile, scripts (outside backend/ and frontend/)
  .env            REAL secrets (git-ignored; never commit or share)
  .env.example    variable names, empty values (copy to .env and fill in)
```

## Prerequisites

- **JDK 21** (the backend builds and runs on Java 21; Docker and Jenkins use pinned JDK 21 images)
- **Node LTS** and npm (frontend)
- **Docker** (with BuildKit enabled: `DOCKER_BUILDKIT=1`)
- **kubectl** + **kustomize** (Kubernetes)
- **AWS CLI** + **eksctl** (EKS deploys)
- A Supabase project with the session-pooler Postgres endpoint and a private Storage bucket

## How to run each part

### Backend (local)

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE="dev"
# Copy .env.example to .env at the repo root and fill in real values first.
.\mvnw spring-boot:run
```

The backend listens on `http://localhost:8080`. Health: `http://localhost:8080/actuator/health`.

### Frontend (local)

```powershell
cd frontend
npm install
npm run dev        # Vite on http://localhost:5173
```

The frontend calls the backend at `VITE_API_BASE_URL` (set in `frontend/.env.local`).

### Run both together with Docker Compose

```powershell
# At the repo root:
docker compose up --build
```

- `backend` on port 8080 (`env_file: .env`)
- `frontend` (Nginx) on port 8081
- No database container: the database is Supabase, configured through `.env`.

Then open `http://localhost:8081/` and log in through the frontend.

## Environment variables

The root `.env` holds backend values. `frontend/.env.local` holds only `VITE_API_BASE_URL` so no secret can reach the browser.

| Variable | Used by | Notes |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | backend | `dev` locally, `prod` in Kubernetes |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | backend | Supabase Session pooler, `jdbc:postgresql://...?sslmode=require` |
| `SUPABASE_URL`, `SUPABASE_SECRET_KEY`, `SUPABASE_BUCKET` | backend | secret key is server-side only |
| `JWT_SECRET` | backend | base64, at least 32 bytes |
| `FILE_ENCRYPTION_ACTIVE_KEY_ID`, `FILE_ENCRYPTION_KEY_<ID>` | backend | 32-byte base64 keys; losing a key makes its files unrecoverable |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | backend | first-run only; leave unset after the admin exists |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM` | backend | optional in dev |
| `APP_FRONTEND_URL`, `APP_CORS_ALLOWED_ORIGINS` | backend | email links and CORS |
| `APP_LEGAL_TERMS_VERSION`, `APP_LEGAL_PRIVACY_VERSION` | backend | e.g. `1.0` |
| `VITE_API_BASE_URL` | frontend, build time | `http://localhost:8080/api` in dev, `/api` in production |

See `.env.example` for names with empty values and one comment per variable.

## How to deploy

1. Fill in `.env` from `.env.example` (never commit it).
2. Build and push images (Jenkins builds the backend; `deploy/scripts/deploy-frontend.sh` builds the frontend).
3. Create the Kubernetes Secret `infoveri-secrets` from `.env` using `deploy/scripts/create-secrets.ps1` or `create-secrets.sh` (administrator only; Jenkins never handles encryption keys).
4. Apply Kustomize: `kubectl apply -k deploy/k8s/overlays/prod`.
5. Full details: `docs/DEPLOYMENT.md`.

## Security

- No secret or key is stored in Git. `.env` is git-ignored.
- Encryption keys must be backed up offline outside Git.
- Jenkins uses scoped credentials (`dockerhub-credentials`, `slack-token`) and a scoped IAM role; it never receives the encryption keys.
- Do not expose Jenkins, SonarQube, or Prometheus ports publicly.
