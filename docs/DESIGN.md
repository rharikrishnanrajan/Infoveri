# Infoveri – Design System

Infoveri is a secure document management web application for legal and investigation documents (cases, evidence, versions, approvals, audit trail). This file describes the visual design of the screens in the Infoveri canvas so the React frontend can be built to match.

- **Platforms:** Desktop web (1440 px frame) and mobile web (390 px frame)
- **Theme:** Dark only, purple and cyan on near-black
- **Frontend target:** React JS, calling the Spring Boot REST API
- **Design source:** Canvas "Secure DMS – UI Design" (36 boards: 18 desktop and 18 mobile)

---

## 1. Brand

- **Name:** Infoveri. In the wordmark, "Info" is white and "veri" is cyan.
- **Tagline:** Secure Document Management
- **Logo:** Shield containing a document with a magnifying glass and a green checkmark, with node connectors on the sides. The icon is used on a transparent background (white background removed).
- **Logo use:**
  - Use the icon alone on dark backgrounds. The supplied wordmark artwork has dark navy lettering and is unreadable on `#050505`, so the name is set as live text instead.
  - Keep clear space around the icon of at least 1/4 of its width.
  - Only the loading screen uses the real logo so far. The sidebar, login screen and mobile top bar still use a generic shield glyph, which should be replaced with the logo.
- **Voice:** Short, factual and neutral. Labels name the thing ("Upload document", "Request approval"), and system messages say what happened ("Audit chain verified: no tampering detected").

---

## 2. Color

The three brand colors are `#050505`, `#3B0A6B` and a cyan. The cyan was given as `#00ESFF`, which is not a valid hex value. `#00E5FF` is used here, so confirm or correct it.

### Brand
| Token | Hex | Use |
|---|---|---|
| `--bg` | `#050505` | Page background |
| `--purple` | `#3B0A6B` | Active nav item, avatar, logo tile, login hero gradient start |
| `--purple-bright` | `#7C3AED` | Logo tile gradient end only |
| `--cyan` | `#00E5FF` | Primary buttons, links, focus rings, active states, notification dot, "verified" |
| `--cyan-hover` | `#5CF0FF` | Primary button hover |

### Surfaces and borders
| Token | Hex | Use |
|---|---|---|
| `--surface-top` / `--surface-bottom` | `#150D24` / `#0E0817` | Card gradient (top to bottom) |
| `--surface-nav` | `#0A0612` | Sidebar, mobile bars, input background |
| `--surface-hover` | `#1A1030` | Row hover, nav hover, secondary button hover |
| `--border` | `#2A1A45` | Card borders, sidebar edge |
| `--divider` | `#231538` | Table row dividers |
| `--border-input` | `#3A2660` | Input border |
| `--border-btn` | `#4B2E7F` | Secondary button border, dashed drop zone |

### Text
| Token | Hex | Use |
|---|---|---|
| `--text` | `#F2F0F7` | Body and headings |
| `--text-muted` | `#A99FBF` | Subtitles, table headers, captions, inactive nav |
| `--text-faint` | `#7E7396` | Placeholders, footer notes |

### Status and classification
| Meaning | Background | Text |
|---|---|---|
| Secret | `#3A0F22` | `#FF8FA3` |
| Confidential, Pending, Expiring soon | `#3A2A0A` | `#FFC857` |
| Public, Verified, Signed, Active | `#08323A` | `#00E5FF` |
| Log out / destructive nav | transparent (hover `#2A0F1A`) | `#FF8FA3` |
| Verified banner | `#08323A`, border `#0E5B6B` | `#00E5FF` |

Rules:
- Status is never shown by color alone. Every tag and pill also carries a text label.
- `#3B0A6B` is used as a fill with white text, never as text on a dark background (too little contrast).
- Text on cyan fills is always `#050505`.

### CSS variables
```css
:root {
  --bg:#050505; --purple:#3B0A6B; --purple-bright:#7C3AED;
  --cyan:#00E5FF; --cyan-hover:#5CF0FF;
  --surface-top:#150D24; --surface-bottom:#0E0817; --surface-nav:#0A0612; --surface-hover:#1A1030;
  --border:#2A1A45; --divider:#231538; --border-input:#3A2660; --border-btn:#4B2E7F;
  --text:#F2F0F7; --text-muted:#A99FBF; --text-faint:#7E7396;
  --danger:#FF8FA3; --warn:#FFC857;
}
```

---

## 3. Typography

- **Family:** Inter (weights 400, 600, 700), fallback `system-ui, sans-serif`
- **Monospace:** `monospace` for hashes and key fingerprints

| Role | Desktop | Mobile | Weight |
|---|---|---|---|
| Login hero heading | 46 px / 1.15 | 30 px | 700 |
| Loading wordmark | 46 px | 34 px | 700 |
| Page title (h2) | 26 px | 22 px | 700 (letter-spacing -0.01em) |
| Stat number | 32 px | 32 px | 700 |
| Card title | 14–16 px | same | 600 |
| Body, table cells, inputs | 14 px | 14 px | 400 |
| Subtitle under title | 14 px | 14 px | 400, muted |
| Small notes | 13 px | 13 px | 400, muted |
| Table headers, tags, nav labels (mobile) | 12 px | 12 px | 600; table headers uppercase, 0.04em tracking |

Minimum text size is 12 px.

---

## 4. Spacing, shape and elevation

- **Spacing scale:** 4, 6, 8, 12, 16, 20, 24, 32, 40
- **Page padding:** desktop 20 px top, 40 px sides, 32 px bottom; mobile 16 px sides
- **Gap between cards:** 16 px. Gap between fields in a form: 12 px.
- **Card padding:** 20 px (auth cards 32–36 px)
- **Radii:** cards 14 px, buttons and inputs 10 px, nav items 8 px, logo tile 8 px, tags and pills fully round
- **Elevation:** cards use `0 8px 24px rgba(0,0,0,.4)`. Primary buttons have a faint cyan glow, `0 0 18px rgba(0,229,255,.28)`.
- **Page background:** `#050505` with a soft purple radial glow at the top right. The login hero panel uses a diagonal gradient from `#3B0A6B` to `#050505`.

---

## 5. Layout

### Desktop (1440 × 820 minimum)
```
┌────────────┬──────────────────────────────────────┐
│ Sidebar    │ Top bar: breadcrumb          bell    │
│ 248 px     ├──────────────────────────────────────┤
│            │ Page title + subtitle   [action]     │
│ logo       │ Content: cards in flex rows          │
│ nav items  │ (main column 2 : side column 1)      │
│ user block │                                      │
│ Log out    │                                      │
└────────────┴──────────────────────────────────────┘
```

### Mobile (390 × 844 minimum)
```
┌──────────────────────┐
│ Top bar: logo   bell │
├──────────────────────┤
│ Page title           │
│ Cards stacked        │
│ (single column)      │
├──────────────────────┤
│ Bottom nav (5 items) │
└──────────────────────┘
```

Mobile rules:
- Sidebar becomes a top bar and a bottom navigation bar.
- Flex rows stack into one column. Buttons stay inline and grow to share the row.
- Stat cards sit two per row.
- Table header rows are hidden. Each table row becomes a two-column grid of label and value pairs.
- Inputs are full width.
- Auth screens (login, reset password, errors, loading) are centered with 20–24 px padding.

---

## 6. Components

### Sidebar (desktop)
- 248 px wide, `--surface-nav`, 1 px right border
- Items: Dashboard, Cases, Documents, Search, Audit log, Users and roles (icon plus label, 14 px, 44 px touch height)
- Active item: `--purple` fill, white text, 3 px cyan bar on the left
- Bottom: user block (initials avatar, name, role) and a **Log out** item in pink (`#FF8FA3`)

### Top bar (desktop)
Breadcrumb "Infoveri / Page name" on the left. Notification bell on the right, with a cyan dot when there are unread items.

### Bottom nav (mobile)
Five items: Dashboard, Cases, Documents, Search, Audit. Active item is cyan. Users and roles, Approvals and others are reached from within screens and are not yet in the bar.

### Card
Gradient surface, 1 px `--border`, 14 px radius, 20 px padding.

### Buttons
| Type | Style | Use |
|---|---|---|
| Primary | Cyan fill, `#050505` text, bold, glow | Main action per card (Upload, Create case, Sign in) |
| Secondary | Transparent, 1 px `--border-btn`, light text | Cancel, filters, secondary actions |
| Small | Same, padding 8 × 14, 36 px high | Inline row actions (Approve, Reject, Release) |

All buttons are at least 44 px high (36 px for the small variant inside rows). Focus: 2 px cyan outline with 2 px offset.

### Inputs
Dark fill `--surface-nav`, 1 px `--border-input`, 10 px radius, 12 × 14 padding, a visible label above (14 px, 600). Focus: 2 px cyan outline. Placeholders use `--text-faint`. Selects use the same style. Checkboxes are 18 px with a cyan accent.

### Tags and pills
- **Classification tag** (Secret, Confidential, Public): pill with a leading dot
- **Status pill** (Verified, Signed, Pending approval, Active, Expiring soon): pill without dot

### Table (grid rows)
Header row: 12 px uppercase muted text. Data rows: 14 px, 14 px vertical padding, 1 px `--divider` between rows, hover `--surface-hover`. Hashes are shown shortened (e.g. `a3f9…c21e`) in monospace.

### Other patterns
- **Stat card:** muted label above, 32 px number below
- **Verified banner:** `#08323A` fill, cyan text, with a "Re-verify now" button
- **Drop zone:** 2 px dashed `--border-btn`, centered text and a "Choose file" button
- **Document preview placeholder:** `#120B1D` block, 300 px high
- **Progress bar (loading):** 4 px track `#1A1030`, with a 30% wide purple-to-cyan fill that slides

---

## 7. Motion

- Loading screen: logo pulses (scale 1 to 1.045, 2.4 s, ease in out) and the progress bar slides (1.6 s, repeating).
- Hover and focus changes are immediate with no transition.
- All animation is disabled under `prefers-reduced-motion: reduce`.

---

## 8. Accessibility

- Text contrast: `--text` and `--text-muted` on the dark surfaces are well above the 4.5:1 minimum. Cyan on `#050505` is above 10:1.
- Every input has a visible `<label>`. Icon-only controls need an `aria-label`.
- Keyboard focus is always visible (cyan outline).
- The loading status line uses `role="status"` and `aria-live="polite"`.
- Do not use color alone for meaning (see Status rules above).
- Touch targets are at least 44 px, except small inline row buttons (36 px).

---

## 9. Screens

Screens 1 to 18 exist as a desktop board and a mobile board in the design canvas (mobile file names have the prefix `M_`). Screen 19 and the legal pages (`/terms`, `/privacy`) are specified in the frontend prompt and follow the same design rules.

| # | Screen | Desktop file | Purpose | Suggested route |
|---|---|---|---|---|
| 1 | Loading | `Loading` | App start, logo, progress | (initial load) |
| 2 | Login | `Main` | Email or badge ID and password | `/login` |
| 3 | Reset password | `Forgot` | Request a reset link | `/forgot-password` |
| 4 | Dashboard | `Dashboard` | Stats, recent documents, recent activity | `/` |
| 5 | Cases | `CasesList` | Filterable case list | `/cases` |
| 6 | Create case | `CaseNew` | Case number, title, classification, lead officer | `/cases/new` |
| 7 | Case details | `Case` | Documents with versions, hashes, status. Team and chain of custody. | `/cases/:id` |
| 8 | Upload document | `Upload` | File, metadata, optional digital signature | `/documents/upload` |
| 9 | Document details | `Document` | Preview, version history, integrity, share, approval | `/documents/:id` |
| 10 | Search | `SearchResults` | Full-text results with filters | `/search` |
| 11 | Approvals | `Approvals` | Review queue, approve or reject with comment | `/approvals` |
| 12 | Shared with me | `Shared` | Documents shared to the user, with expiry | `/shared` |
| 13 | Audit log | `Audit` | Append-only log, chain verification, filters | `/audit` |
| 14 | Reports | `Reports` | Export audit, custody, integrity and access reports | `/reports` |
| 15 | Retention and legal hold | `Retention` | Retention policies and documents on hold | `/retention` |
| 16 | Users and roles | `Users` | User table, invite, role list | `/admin/users` |
| 17 | Profile and security | `Profile` | Account, password, signing key, two-step | `/profile` |
| 18 | Error pages | `Errors` | 403 Access denied and 404 Not found | `/403`, `*` |
| 19 | Accept terms | (not in the original canvas) | Shown after login until the current Terms and Privacy Policy are accepted: card with summary, links, checkbox, Continue and Log out | `/accept-terms` |

### Key content rules for the screens
- **Documents** show: title, type, classification tag, version, shortened SHA-256, status.
- **Integrity** is shown wherever a document appears (verified hash, signature status).
- **Audit entries** show: time, user, action, document, entry hash. The page header states "Append-only. Each entry stores the hash of the one before it."
- **Roles** in the design: Admin, Investigating Officer, Prosecutor, Court clerk, Forensic analyst, Auditor (read-only).
- **Classification levels:** Secret, Confidential, Public.

### Placeholders
Names, departments, case titles, retention periods and all statistics in the design are sample data. Square brackets (`[Officer name]`, `[0] years`) mark values that must come from the API.

---

## 10. Implementation notes (React)

- Build the tokens in section 2 as CSS variables or a Tailwind theme, and the components in section 6 as shared components (`Card`, `Button`, `Input`, `Select`, `Tag`, `StatusPill`, `DataRow`, `Sidebar`, `BottomNav`, `TopBar`).
- Use one responsive layout. Switch from the sidebar layout to the top bar plus bottom nav layout below about 768 px.
- Role-based visibility: hide nav items and actions the user's role cannot use, and still enforce access on the server.
- Show the loading screen only for the initial session check. Use skeleton or inline loading states elsewhere.

---

## 11. Known gaps and next steps

- The sidebar lacks entries for Approvals, Shared with me, Retention and Reports. Add them (and decide which appear in the mobile bottom nav or a "More" menu).
- Replace the generic shield glyph in the sidebar, login, mobile bar and favicon with the real Infoveri logo.
- Confirm the cyan value (`#00E5FF`).
- Not yet designed: empty states, loading skeletons, form validation errors, toasts, confirmation dialogs, and the notification panel opened from the bell.
- Figma import is pending. A zip of standalone HTML files for every screen (`secure-dms-figma-export.zip`) is available.
