# Infoveri Frontend

React + Vite frontend for the Infoveri secure document management system. Calls the Infoveri Spring Boot backend API and nothing else. No Supabase client, no secrets in the browser.

## Tech stack

- React 19 with Vite, JavaScript (JSX)
- React Router 7, TanStack Query 5, axios
- React Hook Form + Zod for forms
- Tailwind CSS v4 (theme from `docs/DESIGN.md`)
- Inter font (self-hosted via `@fontsource-variable/inter`)
- lucide-react icons, Radix UI primitives (dialog, dropdown, tabs)
- react-markdown + rehype-sanitize for legal pages
- Vitest + React Testing Library + MSW for tests
- oxlint for linting

## Getting started

### Install dependencies

```powershell
cd D:\Infoveri\frontend
npm install
```

### Environment variables

Create `frontend/.env.local` (git-ignored, never commit real values):

```ini
# Base URL of the Infoveri backend API.
# Local development: http://localhost:8080/api
# Production: /api (served by the same origin)
VITE_API_BASE_URL=http://localhost:8080/api

# Development and tests only: serve the in-browser MSW mock API instead of the
# real backend. Never enable this in production builds.
VITE_USE_MOCKS=false
```

Only variables prefixed `VITE_` reach the browser. The root `D:\Infoveri\.env` holds backend secrets and must never be read by the frontend.

### Run the dev server

```powershell
npm run dev
```

The dev server runs on port 5173. MSW mock API is enabled when `VITE_USE_MOCKS=true` (default `false`). Legal documents are synced from `D:\Infoveri\legal\` to `frontend/public/legal/` automatically before dev and build (`npm run sync-legal`).

### Run tests

```powershell
npm test
```

Runs Vitest in CI mode. Mocks (MSW) are used for all API calls in tests.

### Run lint

```powershell
npm run lint
```

Runs oxlint. Must exit clean (exit code 0).

### Build for production

```powershell
npm run build
```

Output goes to `frontend/dist/`. Legal documents are synced automatically before the build. The generated `public/legal/` copies are git-ignored.

### Preview production build

```powershell
npm run preview
```

## Project structure

```
src/
  app/            Router, providers, layouts, route guards
  api/            Axios instance + one module per resource
  components/     Shared UI components (Button, Card, DataTable, Modal, etc.)
  features/       Feature screens (auth, cases, documents, dashboard, ...)
  hooks/          useAuth, usePermissions, useDebounce, useMediaQuery
  lib/            Formatters, constants, permissions, crypto keys, download
  styles/         Tailwind tokens and CSS
  mocks/          MSW handlers and mock data (dev and tests only)
public/
  legal/          Generated copies of legal documents (git-ignored)
```

## Screens

All 19 screens from `prompts/02_FRONTEND_PROMPT.md` are implemented:

| # | Screen | Route |
|---|--------|-------|
| 1 | Loading (session check) | Initial load |
| 2 | Login | `/login` |
| 3 | Reset password | `/forgot-password`, `/reset-password?token=` |
| 4 | Accept terms | `/accept-terms` |
| 5 | Dashboard | `/` |
| 6 | Cases | `/cases` |
| 7 | Create case | `/cases/new` |
| 8 | Case details | `/cases/:id` |
| 9 | Upload document | `/documents/upload` |
| 10 | Document details | `/documents/:id` |
| 11 | Search | `/search` |
| 12 | Approvals | `/approvals` |
| 13 | Shared with me | `/shared` |
| 14 | Audit log | `/audit` |
| 15 | Reports | `/reports` |
| 16 | Retention and legal hold | `/retention` |
| 17 | Users and roles | `/admin/users` |
| 18 | Error pages (403, 404) | `/403`, `*` |
| 19 | Terms / Privacy | `/terms`, `/privacy` |

Role-based visibility: ADMIN, INVESTIGATING_OFFICER, PROSECUTOR, COURT_CLERK, FORENSIC_ANALYST, AUDITOR. Audit log, Reports, and Users are restricted by role.

## Design

Theme tokens from `docs/DESIGN.md` (dark theme, purple `#3B0A6B` and cyan `#00E5FF`). CSS variables in `src/styles/tokens.css`, mapped to Tailwind in `src/styles/index.css`. Test at 390 px, 768 px, and 1440 px.

## Mock API (development and tests only)

MSW handlers in `src/mocks/handlers.js` simulate the backend. Mock data in `src/mocks/data.js`. Enable with `VITE_USE_MOCKS=true` in dev. Mocks are excluded from production builds.

## Test accounts (mock data only)

| Role | Email | Password | Legal accepted |
|------|-------|----------|----------------|
| Admin | admin@infoveri.test | Admin@12345 | Yes |
| Investigating Officer | officer@infoveri.test | Officer@12345 | No |
| Prosecutor | prosecutor@infoveri.test | Prosecutor@12345 | Yes |
| Forensic Analyst | forensic@infoveri.test | Forensic@12345 | Yes |
| Court Clerk | clerk@infoveri.test | Clerk@12345 | Yes |
| Auditor | auditor@infoveri.test | Auditor@12345 | Yes |

## Backend contract

The canonical API definition is `docs/API_CONTRACT.md`. If the backend differs from the contract, adapt only inside `src/api/`. Never invent endpoints.

## Rules

- JWT kept in memory + sessionStorage (never localStorage)
- No Supabase client in the frontend
- No `dangerouslySetInnerHTML` except sanitized search snippets
- No inline styles or one-off colors; use theme tokens
- No secrets or tokens in code, logs, or localStorage
- Accessibility: visible labels, focus-visible outlines, `role="status"` for loading, `prefers-reduced-motion` respected
- Lint, tests, and build must all pass before merging
