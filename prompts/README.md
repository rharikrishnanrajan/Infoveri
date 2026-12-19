# Infoveri build prompts: how to use them

Copy this whole folder structure into `D:\Infoveri` (the folders `prompts`, `docs`, `legal` and `sql` go at the root, next to `backend` and `frontend`). Delete the old prompt files: `INFOVERI_BACKEND_PROMPT.md`, `INFOVERI_BACKEND_PROMPT_COMPLETE.md`, `INFOVERI_FRONTEND_PROMPT.md`, `INFOVERI_MONOREPO_DEVOPS_PROMPT.md`.

## Run order

1. **Once, in the Supabase SQL Editor:** run `sql/storage_bucket_encrypted_files.sql` (lets the bucket accept encrypted files).
2. **Backend:** give `prompts/01_BACKEND_PROMPT.md` to your AI coding tool, working in `D:\Infoveri\backend`.
3. **Frontend:** give `prompts/02_FRONTEND_PROMPT.md`, working in `D:\Infoveri\frontend`. (It can run in parallel with step 2, because both follow `docs/API_CONTRACT.md`.)
4. **Deployment:** give `prompts/03_DEPLOYMENT_PROMPT.md`, working in `D:\Infoveri`.

Each prompt tells the tool to work step by step and to stop and ask when something conflicts.

## Shared documents (do not let the tools edit them)

| File | Purpose |
|---|---|
| `docs/API_CONTRACT.md` | The one API definition used by backend and frontend |
| `docs/DESIGN.md` | Design tokens, components, accessibility rules |
| `legal/TERMS_AND_CONDITIONS.md`, `legal/PRIVACY_POLICY.md` | Legal texts (fill in the `[brackets]`, then have a lawyer review) |

## What was found when the four old prompts were compared, and what changed

| Problem in the old prompts | Fix |
|---|---|
| Backend folder was called `dms-backend`; yours is `backend` | All paths now use `D:\Infoveri\backend` |
| Two backend prompts (`BACKEND_PROMPT` and `BACKEND_PROMPT_COMPLETE`) overlapped; the first was outdated | Replaced by one `01_BACKEND_PROMPT.md` |
| The API was described twice (backend and frontend) with different names, for example `GET /users` vs `GET /users/lookup` for the lead-officer picker | One shared `docs/API_CONTRACT.md`; both prompts point to it |
| The frontend prompt depended on a `reference/` folder of images | Removed. The frontend is now built from written screen specs plus `docs/DESIGN.md` |
| The frontend prompt asked for a new project at `D:\infoveri-frontend` | Now works in the existing `D:\Infoveri\frontend` |
| Docker, Kubernetes and Jenkins instructions were spread over three prompts and put inside the backend and frontend folders | Moved into one deployment prompt; all deployment files live in `D:\Infoveri\deploy\`, outside both apps |
| The Jenkinsfile location was `dms-backend/Jenkinsfile` | Now `deploy/jenkins/Jenkinsfile.backend`, still backend-only as you asked |
| Secrets: the prompts said "environment variables" but not where they live | Real values live only in `D:\Infoveri\.env`; the tools are told never to open or print it |
| Files were stored unencrypted in Supabase, and the storage path contained the original file name | Backend now encrypts every file (AES-256-GCM, a new key per file, wrapped by a master key from `.env`) and stores it under an opaque name |
| Bucket allowed only PDF, image and Word types, which would reject encrypted files | `sql/storage_bucket_encrypted_files.sql` |
| No legal pages or consent | Terms and Privacy documents, public `/terms` and `/privacy` pages, and a required accept screen (recorded in the audit log, no table change) |
| Frontend and backend used different variable names for CORS, URLs and versions | One variable list, repeated identically in the backend and deployment prompts |
| Frontend `.env` rules were not clear | The frontend has its own `frontend/.env.local` with only `VITE_API_BASE_URL`, so a secret cannot reach the browser |
