# Infoveri API contract

This is the single source of truth for the REST API. The backend implements it and the React frontend calls it. If either side needs a change, update this file first and tell me.

**Conventions**
- IDs are UUID strings, enums are UPPER_CASE strings, dates are ISO-8601 UTC (`2026-12-15T10:30:00Z`).
- Paging: query `page` (0-based) and `size` (default 20, max 100), plus optional `sort=field,asc|desc`. Paged response: `{ "content": [...], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 }`.
- Errors: `{ "timestamp", "status", "error", "message", "path", "fieldErrors": [{ "field", "message" }] }` (`fieldErrors` only for 400 validation errors). Use 400, 401, 403, 404, 409 (conflict, for example duplicate case number) and 413 (file too large).
- `204 No Content` for actions with no result. `201` with the created resource for creates.

| Area | Method and path | Notes |
|---|---|---|
| **Auth** | `POST /auth/login` | body `{identifier, password}` (email or badge ID) returns `{token, expiresAt, user, legalAccepted}` |
| | `GET /auth/me` | current user: id, fullName, email, role, department, status, twoFactorEnabled, keyFingerprint |
| | `POST /auth/forgot-password` | `{email}`, always 204 |
| | `POST /auth/reset-password` | `{token, newPassword}`, 204. Also used to set a password from an invite link. |
| **Legal** | `GET /legal/status` | `{termsVersion, privacyVersion, accepted, acceptedAt}` for the caller; works before acceptance |
| | `POST /legal/accept` | `{termsVersion, privacyVersion}`, 204. Writes an audit entry `TERMS_ACCEPTED` (this is the record of consent; no table change needed). |
| **Profile** | `PUT /users/me` | `{fullName}` |
| | `PUT /users/me/password` | `{currentPassword, newPassword}` |
| | `PUT /users/me/signing-key` | `{publicKeyPem}`; the server computes and stores the fingerprint |
| **Users** (ADMIN) | `GET /users?q=&role=&status=&page=` | paged |
| | `POST /users/invite` | `{email, fullName, role, departmentId, badgeId}`; creates an INVITED user and sends a set-password link |
| | `PATCH /users/{id}` | `{role, status, departmentId}` |
| | `GET /users/lookup?q=&role=` | any signed-in user; returns only `{id, fullName, role}` for pickers (lead officer, share, reviewer) |
| | `GET /departments`, `POST /departments` | create is ADMIN only |
| **Cases** | `GET /cases?q=&status=&page=` | only cases the caller can access |
| | `POST /cases` | `{caseNumber, title, description, classification, leadOfficerId}`; 409 if the case number exists |
| | `GET /cases/{id}` | includes the caller's access level, member count, document count |
| | `PATCH /cases/{id}` | `{title, description, classification, status, leadOfficerId}` |
| | `GET /cases/{id}/members` | |
| | `PUT /cases/{id}/members/{userId}` | `{access}`; adds or changes a member |
| | `DELETE /cases/{id}/members/{userId}` | |
| | `GET /cases/{id}/documents?page=` | |
| **Documents** | `POST /documents` | `multipart/form-data`: part `metadata` (JSON `{caseId, docType, title, classification, tags[], retentionPolicyId}`) and part `file`. Creates the document and version 1. |
| | `POST /documents/{id}/versions` | multipart part `file`; creates the next version |
| | `GET /documents/{id}` | metadata, current version, approval status, active legal hold, caller's permissions |
| | `PATCH /documents/{id}` | `{title, docType, classification, tags}` |
| | `GET /documents/{id}/versions` | version number, file name, size, sha256, signature info, uploader, date |
| | `GET /documents/{id}/versions/{versionId}/download` | the backend decrypts the stored file and streams the original; `Content-Disposition` attachment; `Content-Type` from the stored `mime_type` |
| | `POST /documents/{id}/versions/{versionId}/verify` | decrypts the file and recomputes SHA-256 of the original: `{valid, encryptionValid, expectedSha256, actualSha256, checkedAt}` |
| | `POST /documents/{id}/versions/{versionId}/signature` | `{signatureBase64, algorithm}`; server verifies it before saving |
| | `GET /documents/{id}/chain-of-custody` | JSON timeline built from the audit log |
| | `GET, POST /documents/{id}/comments` | |
| **Shares** | `POST /documents/{id}/shares` | `{userId, access, expiresAt}` |
| | `GET /documents/{id}/shares` | |
| | `DELETE /documents/{id}/shares/{shareId}` | revoke (sets `revoked_at`) |
| | `GET /shares/with-me` | documents shared with the caller, with access, sharer, expiry |
| **Approvals** | `POST /documents/{id}/approvals` | `{reviewerId?}`; sets status PENDING |
| | `GET /approvals/pending` | pending items for the caller |
| | `POST /approvals/{id}/approve` | `{comment?}` |
| | `POST /approvals/{id}/reject` | `{comment}` (required) |
| **Legal hold and retention** | `POST /documents/{id}/legal-hold` | `{reason}` |
| | `DELETE /documents/{id}/legal-hold` | release |
| | `GET /legal-holds` | active holds |
| | `GET, POST /retention-policies`, `PUT /retention-policies/{id}` | write is ADMIN only |
| | `PUT /documents/{id}/retention-policy` | `{policyId}` |
| **Search** | `GET /search?q=&caseId=&type=&classification=&from=&to=&page=` | full-text, ranked, access-filtered; each hit includes a highlighted snippet (`ts_headline`) |
| **Audit** (ADMIN, AUDITOR) | `GET /audit?userId=&action=&caseId=&from=&to=&page=` | |
| | `GET /audit/verify` | `{isValid, firstBrokenId}` from `verify_audit_chain()` |
| **Reports** (ADMIN, AUDITOR) | `GET /reports/audit.csv?from=&to=` | CSV download, streamed |
| **Notifications** | `GET /notifications?unread=` | |
| | `POST /notifications/{id}/read`, `POST /notifications/read-all` | |
| **Dashboard** | `GET /dashboard` | `{activeCases, documents, pendingApprovals, integrityStatus, recentDocuments[], recentActivity[]}` for the caller |
| **Health** | `GET /actuator/health` (and liveness, readiness) | public; everything else under `/actuator` requires ADMIN |

Rules for this contract:
- Every list or detail endpoint checks access through `AccessPolicy`. Return 404 (not 403) for a case or document the caller has no right to know about, except where the frontend must show "Access denied" (direct URL to a case the user is not a member of: 403 and an audit entry).
- `documents.approval_status` stays in sync with the approvals flow.
- Notifications are created for: approval requested (to reviewer), approval decided (to requester), document shared with you, share expiring in 24 hours (scheduled job), password reset requested (to the user only).
- **Legal gate:** until the caller has accepted the current terms and privacy versions, every endpoint except `/auth/*`, `/legal/*` and `/actuator/health` returns `403` with error code `LEGAL_ACCEPTANCE_REQUIRED`. The frontend then shows the accept-terms screen.
- Error bodies may include a machine-readable `code` field (for example `LEGAL_ACCEPTANCE_REQUIRED`, `ACCOUNT_LOCKED`, `FILE_TYPE_NOT_ALLOWED`).
- File content is never returned by any endpoint except the download endpoint. Storage paths and storage keys are never returned to the client.
