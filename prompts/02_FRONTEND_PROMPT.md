# Prompt: Build the Infoveri frontend (React)

Paste everything below into your AI coding tool (Claude Code, Cursor, Copilot Chat or similar) with **`D:\Infoveri`** open as the workspace, and work only in **`D:\Infoveri\frontend`**. Before you start, read `docs/DESIGN.md` (design tokens and rules) and `docs/API_CONTRACT.md` (the exact API). There are **no reference images**: the written screen specs in this prompt and `docs/DESIGN.md` are the design. Docker, Kubernetes and Jenkins are handled by a separate prompt, so do not create those files here.

---

## Role and goal

You are a senior frontend engineer. Build the **entire frontend of Infoveri**, a secure document management web app for legal and investigation documents (cases, documents with versions, approvals, audit trail), as a React application for desktop and mobile. It calls the Infoveri Spring Boot backend and nothing else.

## Sources of truth

1. `docs/API_CONTRACT.md` for every request and response. Do not invent endpoints. If the backend differs from the contract, adapt only inside `src/api/` and tell me.
2. `docs/DESIGN.md` for colors, typography, spacing, radii, components, motion and accessibility. Use its CSS variables as the Tailwind theme.
3. The screen specs below for layout and content.
4. Sample values in `[brackets]`, counts and names in the specs are placeholders. In the app, all data comes from the API.

**Assets:** the logo icon file (shield with document and checkmark, transparent background) goes in `frontend/src/assets/logo.png`. If it is missing, use a placeholder shield icon from lucide-react and tell me where to drop the real file.

## Tech stack (fixed)

- **React** (current stable) with **Vite**, **JavaScript (JSX)**. No TypeScript unless I ask.
- **React Router**, **TanStack Query**, **axios**, **React Hook Form** with **Zod**.
- **Tailwind CSS** with a theme built from `docs/DESIGN.md`. No component library that imposes its own look; small headless helpers (Radix primitives for dialog, dropdown, tabs) are fine.
- **lucide-react** icons, **Inter** font (self-hosted through the font package, not from a CDN), **react-markdown** with a sanitizer for the legal pages.
- Tests: **Vitest** and **React Testing Library**. Use **MSW** to mock the API in dev and tests only until the backend is reachable; keep mocks in `src/mocks/` and exclude them from production builds.
- **Never** install or use the Supabase client in the frontend. The browser talks only to the backend API.
- Check that library versions are current and compatible before installing.

## Configuration

- `frontend/.env.example` and a git-ignored `frontend/.env.local` with only `VITE_API_BASE_URL` (for example `http://localhost:8080/api`; in production it is `/api`).
- **Do not** read the root `D:\Infoveri\.env` in the frontend. It holds backend secrets. Only variables prefixed `VITE_` may ever reach the browser, and none of them may be secret.
- Dev server on port 5173 (the backend allows CORS from it). Optionally add a Vite dev proxy for `/api`.

## Application structure

```
src/
  app/            router, providers, layouts, route guards
  api/            axios instance and one module per resource (auth, legal, cases, documents, ...)
  components/     Button, Input, Select, Textarea, Checkbox, Card, Tag, StatusPill, DataTable/DataRow,
                  Tabs, Modal, ConfirmDialog, Toast, EmptyState, Skeleton, FileDropzone, HashText,
                  Sidebar, TopBar, BottomNav, MoreSheet, PageHeader, Logo
  features/       auth, legal, dashboard, cases, documents, search, approvals, shares, audit,
                  reports, retention, users, profile, notifications
  hooks/          useAuth, usePermissions, useDebounce, useMediaQuery
  lib/            formatters (date, size, hash shortening), constants, permission rules
  styles/         tailwind and tokens
  mocks/          MSW handlers (dev and tests only)
public/legal/     copies of the legal documents (see "Legal pages")
```

## Layout and responsiveness

- **Desktop (768 px and up):** sidebar (248 px) plus top bar (breadcrumb "Infoveri / Page" and the notification bell) plus content. Sidebar items, in order, with role-based visibility: Dashboard, Cases, Documents (sub-items Approvals and Shared with me), Search, Audit log, Reports, Retention, Users and roles; then the user block (initials avatar, name, role) with Profile and **Log out** at the bottom. Audit log and Reports show for ADMIN and AUDITOR only. Users and roles shows for ADMIN only. Active item: purple fill, cyan bar on the left.
- **Mobile (below 768 px):** top bar with logo and bell, and a bottom navigation (Dashboard, Cases, Documents, Search, Audit) plus a **More** sheet for everything else (Approvals, Shared with me, Reports, Retention, Users and roles, Profile, Terms, Privacy, Log out). Flex rows stack into one column, buttons stay inline and grow to share the row, stat cards go two per row, table header rows are hidden and each row becomes label and value pairs, inputs are full width, buttons are at least 44 px high.
- Test at 390 px, 768 px and 1440 px.

## Screen specs (build all 19)

Every list screen has loading skeletons, an empty state and an error state. Every screen has a mobile layout as described above. API calls are in `docs/API_CONTRACT.md`.

| # | Screen and route | Layout and content |
|---|---|---|
| 1 | **Loading** (shown during the session check) | Full-screen `#050505` with a soft purple radial glow. Centered logo icon (about 210 px desktop, 150 px mobile) with a slow pulse and a faint cyan glow. Under it "Info" in white and "veri" in cyan (46 px bold desktop, 34 px mobile), then "SECURE DOCUMENT MANAGEMENT" in small muted capitals with wide letter spacing. A 4 px progress bar (purple to cyan) that slides, the line "Verifying secure connection…" (`role="status"`), and a footer "Encrypted storage · SHA-256 verified · Every action audited". No animation under reduced motion. |
| 2 | **Login** `/login` | Desktop: two halves. Left: hero with a diagonal gradient from `#3B0A6B` to `#050505`, small cyan label INFOVERI, heading "Legal and investigation documents, protected end to end", a short paragraph, three feature lines (role-based access per case; SHA-256 integrity checks and digital signatures; hash-chained audit log). Right: a 400 px card titled "Sign in" with fields "Email or badge ID" and "Password" (show and hide toggle), a primary "Sign in" button, a "Forgot password?" link, the note "Access is logged and monitored.", and small links Terms and Privacy. Mobile: compact hero on top, the form below. Show server errors (invalid credentials, locked account) inline. |
| 3 | **Reset password** `/forgot-password`, `/reset-password?token=` | Centered logo and a 400 px card. Request: email field, "Send reset link", "Back to sign in". The page always shows the same confirmation message, whether or not the email exists. Reset: new password and confirm fields with a strength hint, "Set password". The same page sets the first password from an invite link. |
| 4 | **Accept terms** `/accept-terms` | Shown after login while `legalAccepted` is false. Centered card "Before you continue": a two-line summary, links to the Terms and the Privacy Policy (open in a new tab), a checkbox "I have read and agree to the Terms and Conditions and the Privacy Policy", a primary "Continue" button disabled until checked, and a "Log out" link. On Continue, call `POST /legal/accept` with the versions from `GET /legal/status`. The route guard sends every protected route here until accepted. |
| 5 | **Dashboard** `/` | Title and subtitle, a search input on the right. Four stat cards (Active cases, Documents, Pending approvals, Integrity checks): muted label above a 32 px number. Below, two columns: a "Recent documents" card (2/3 width) as a table of title, type and classification tag, and a "Recent activity" card (1/3 width) with short lines such as "[Officer] uploaded FR-118 v2". |
| 6 | **Cases** `/cases` | Header with "New case" button (hidden without permission). A filter row (text filter, status select). Table: Case no. (link), Title, Officer, Status, Classification tag. Server-side paging. |
| 7 | **Create case** `/cases/new` | A form card (2/3 width): case number, title, description (textarea), classification select, lead officer select (from `GET /users/lookup`), buttons "Create case" and "Cancel". A right card explains access: only the lead officer sees the case until members are added. Show a 409 duplicate case number on the field. |
| 8 | **Case details** `/cases/:id` | A "Back to cases" link, the case number as the title, a subtitle (officer, status, classification). Left card "Documents" with an "Upload document" button and a table: Title, Type, Version, short SHA-256 in monospace, Status pill (Verified, Signed, Pending approval). Right column: a "Case team" card (member rows with access level; add, change and remove for EDIT-level users) and a "Chain of custody" card with a short explanation and an "Export report" button. |
| 9 | **Upload document** `/documents/upload` | Left card (2/3): a dashed drop zone ("Drag a PDF, image or Word file here", "Choose file"), then case select, document type select, title, classification select, tags (comma separated), buttons "Upload" and "Cancel". Right card (1/3): "What happens on upload" (1. SHA-256 is calculated, 2. file is encrypted and stored in a private bucket, 3. version is recorded, 4. audit entry is written) and a checkbox "Sign this document with my digital key". Check file type and size on the client; show upload progress. |
| 10 | **Document details** `/documents/:id` | Back link to the case, title with a classification tag. Left (2/3): a preview card (about 300 px high; PDF or image from the download endpoint as a blob, otherwise a "Preview not available" message), a "Version history" card (Version, Uploaded by, Date, shortened hash), and comments. Right (1/3): an **Integrity** card (hash verified, signed by, "Verify again" button showing the result of the verify endpoint), a **Share** card (user select, access, "Access expires" select, Share button, list of active shares with Revoke), an **Approval** card (status and "Request approval"), and legal hold status. |
| 11 | **Search** `/search` | A large search input, filter buttons (Case, Type, Classification, Date), a result count, then result cards: title link, classification tag, "type · case" line, a snippet with the matched words emphasized (render the snippet safely; allow only the highlight tag). |
| 12 | **Approvals** `/approvals` | Buttons Pending, Approved, Rejected. Left (2/3): a table of Document, Case, Requested by, Date, and small Approve and Reject buttons (only for roles that may decide). Right (1/3): a "Review comment" textarea, required when rejecting. Confirm dialog on reject. |
| 13 | **Shared with me** `/shared` | Table: Document, Shared by, Access, Expires, Status pill (Active, or Expiring soon in amber). |
| 14 | **Audit log** `/audit` | Header. A banner "Audit chain verified: no tampering detected" in cyan on a dark teal fill with a "Re-verify now" button (from `GET /audit/verify`; if invalid, show a red banner naming the first broken entry). A filter row (User, Action, Case, Date range). A table: Time, User, Action, Document, short entry hash in monospace. |
| 15 | **Reports** `/reports` | Two by two cards: Audit report, Chain of custody, Integrity summary, Access report. Each has a short description, a period select and an "Export" button. Download results through the API. |
| 16 | **Retention and legal hold** `/retention` | Left card (2/3): "Retention policies" table (Policy, Applies to, Keep for) and an "Add policy" button (ADMIN). Right card (1/3): "Documents on legal hold" rows with a Release button (confirm dialog), a "Place document on hold" button (reason required), and the note that a document on hold cannot be deleted or archived. |
| 17 | **Users and roles** `/admin/users` | Header with "Invite user". Left (2/3): table (Name, Role, Department, Status) with inline role and status changes. Right (1/3): a list of the six roles with one-line descriptions. ADMIN only. |
| 18 | **Profile and security** `/profile` | Left column: "Account" card (name, email, role read-only) and "Change password" card. Right column: "Digital signing key" card (fingerprint in monospace, Active pill, "Rotate key", "Download public key"; the private key is never uploaded) and a "Require two-step verification" checkbox card. Links to Terms and Privacy at the bottom. |
| 19 | **Error pages** `/403`, `*` | A centered card with a large cyan code (403 or 404), a heading ("Access denied" or "Page not found"), one explanatory sentence ("This attempt has been logged." for 403) and two buttons (Request access or Dashboard; Dashboard or Search). |

**Also build:** the notification panel opened from the bell (list, mark as read, mark all as read), toasts, confirmation dialogs, empty states and skeleton loaders. They are not in the specs above, so base them on `docs/DESIGN.md` and keep them consistent.

## Legal pages

- The legal documents are written in `D:\Infoveri\legal\` (`TERMS_AND_CONDITIONS.md`, `PRIVACY_POLICY.md`). Do not edit them.
- Add a script `npm run sync-legal` that copies them to `frontend/public/legal/` (Windows and Linux safe), and run it automatically before `dev` and `build`. Do not commit the copies if they are generated; add them to `.gitignore`.
- Public routes `/terms` and `/privacy` fetch the Markdown from `/legal/...` and render it with `react-markdown` (sanitized, no raw HTML), with a readable layout, a table of contents for long documents, a "last updated" line, and a print button. Both are reachable without logging in.
- Links to Terms and Privacy appear on the login page, the accept-terms screen, the profile page, the mobile More sheet, and a small footer.

## Behavior rules

- **Auth:** keep the JWT in memory and mirror it in `sessionStorage` so a refresh keeps the session; never `localStorage`. Attach it in an axios interceptor. On 401, clear the session and go to `/login` with a return path. On 403 with code `LEGAL_ACCEPTANCE_REQUIRED`, go to `/accept-terms`. On any other 403, show the Access denied page.
- **Route guards and permissions:** a `ProtectedRoute` and a `usePermissions` hook decide what each role (ADMIN, INVESTIGATING_OFFICER, PROSECUTOR, COURT_CLERK, FORENSIC_ANALYST, AUDITOR) sees. Hide actions a role cannot use, but never rely on this for security; the server enforces access.
- **Roles:** only PROSECUTOR, COURT_CLERK and ADMIN see Approve and Reject. Case member levels (VIEW, COMMENT, UPLOAD, EDIT) decide who sees upload, edit and team buttons.
- **Tags and pills:** classification tags (Secret, Confidential, Public) and status pills use the colors and dot from `docs/DESIGN.md`. Color is never the only signal.
- **Hashes** are shown shortened (`a3f9…c21e`) in monospace with a "copy full hash" action.
- **Upload:** drag and drop plus file picker, client check of type (PDF, JPEG, PNG, TXT, DOC, DOCX) and size (max 50 MB), progress bar, clear success and error messages. The optional "sign with my key" step uses the Web Crypto API to sign the SHA-256 hash with a private key the user supplies from a file; that key is **never sent to the server and never stored by the app**. If this is too large for a first version, build the UI, leave a clearly marked TODO, and tell me.
- **Download and preview:** through the backend endpoint with the JWT, fetched as a blob. The backend returns the decrypted original file. Never show storage paths or keys, and revoke blob URLs after use.
- **Tables:** server-side paging and sorting, debounced filters, filters kept in URL query parameters.
- **Forms:** inline validation tied to fields, submit disabled while saving, input kept on server errors.
- **Safe rendering:** never use `dangerouslySetInnerHTML` except for the search snippet after sanitizing; escape everything else.
- **Dates and sizes:** shown in the user's locale and time zone.

## Accessibility and quality

- Follow `docs/DESIGN.md`: visible label on every input, visible keyboard focus (cyan outline), `aria-label` on icon-only buttons, modals trap focus and close with Escape, the loading status uses `role="status"`, respect `prefers-reduced-motion`.
- No console errors or warnings, no unused code. Lighthouse accessibility score of 90 or higher on the main screens.
- Tests for: login and the legal gate, route guards and role visibility, upload validation, table filters, and the formatters. Aim for meaningful tests, not a coverage number.
- `README.md` in `frontend/`: install, run, test, build, environment variables, structure.

## Order of work

1. **Foundation:** Vite project in `D:\Infoveri\frontend` (keep what exists if there is already a project, and report what you found), Tailwind theme from `docs/DESIGN.md`, fonts, router, providers, axios client, auth context.
2. **Shared components** with an internal preview page at `/dev/components` (development only).
3. **Layouts:** desktop shell, mobile shell, auth layout, loading screen.
4. **Auth and legal:** Login, Reset password, Accept terms, Terms and Privacy pages, Error pages, Profile.
5. **Core screens:** Dashboard, Cases, Create case, Case details.
6. **Documents:** Upload, Document details, Search, Shared with me, Approvals.
7. **Governance:** Audit log, Reports, Retention and legal hold, Users and roles.
8. **Notification panel, toasts, dialogs, empty and loading states.**
9. **Tests, accessibility pass, README.**

After each step: run lint, tests and `npm run build`, check the result at 390 px and 1440 px, and give me a short summary of what you built, what you assumed, and what to check by hand. Stop and ask me if the backend contract does not match, rather than guessing silently.

## Rules

- Do not copy placeholder text or sample numbers from the specs into the app.
- No inline styles or one-off colors; use the theme tokens. If a value is missing, add it to the theme and tell me.
- Do not invent features or screens that are not listed here.
- Do not store secrets or tokens in `localStorage`, code, or logs. Do not open or print `D:\Infoveri\.env`.
- Keep components small, clearly named, and reused wherever a pattern repeats.

## Done when

- All 19 screens exist and match the specs at 390 px and 1440 px.
- With the real backend I can log in, accept the terms, see the dashboard, create a case, upload a document, see its hash, search for it, request and decide an approval, share it, verify its integrity, and see every action in the audit log.
- Role-based visibility works for each role, and `/terms` and `/privacy` work when logged out.
- `npm run lint`, `npm test` and `npm run build` pass.
