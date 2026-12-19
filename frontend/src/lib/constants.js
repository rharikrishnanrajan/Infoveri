export const ROLE_NAMES = {
  ADMIN: 'ADMIN',
  INVESTIGATING_OFFICER: 'INVESTIGATING_OFFICER',
  PROSECUTOR: 'PROSECUTOR',
  COURT_CLERK: 'COURT_CLERK',
  FORENSIC_ANALYST: 'FORENSIC_ANALYST',
  AUDITOR: 'AUDITOR',
}

export const ROLE_LABELS = {
  ADMIN: 'Admin',
  INVESTIGATING_OFFICER: 'Investigating officer',
  PROSECUTOR: 'Prosecutor',
  COURT_CLERK: 'Court clerk',
  FORENSIC_ANALYST: 'Forensic analyst',
  AUDITOR: 'Auditor (read-only)',
}

export const ROLE_DESCRIPTIONS = {
  ADMIN: 'Manages users, roles, retention policies and the audit trail.',
  INVESTIGATING_OFFICER: 'Leads cases, uploads documents and manages the case team.',
  PROSECUTOR: 'Reviews case documents and approves or rejects them.',
  COURT_CLERK: 'Files and reviews court documents, including approvals.',
  FORENSIC_ANALYST: 'Uploads and verifies forensic documents within assigned cases.',
  AUDITOR: 'Read-only access to the audit trail, reports and permitted cases.',
}

export const CLASSIFICATIONS = {
  SECRET: { value: 'SECRET', label: 'Secret' },
  CONFIDENTIAL: { value: 'CONFIDENTIAL', label: 'Confidential' },
  PUBLIC: { value: 'PUBLIC', label: 'Public' },
}

export const CLASSIFICATION_LABELS = {
  SECRET: 'Secret',
  CONFIDENTIAL: 'Confidential',
  PUBLIC: 'Public',
}

export const ACCESS_LEVELS = {
  VIEW: 'VIEW',
  COMMENT: 'COMMENT',
  UPLOAD: 'UPLOAD',
  EDIT: 'EDIT',
}

export const ACCESS_LEVEL_LABELS = {
  VIEW: 'View',
  COMMENT: 'Comment',
  UPLOAD: 'Upload',
  EDIT: 'Edit',
}

export const CASE_STATUS_LABELS = {
  UNDER_INVESTIGATION: 'Under investigation',
  CHARGE_SHEET_FILED: 'Charge sheet filed',
  IN_COURT: 'In court',
  CLOSED: 'Closed',
}

export const DOCUMENT_TYPES = [
  { value: 'FIR', label: 'FIR' },
  { value: 'POLICE_REPORT', label: 'Police report' },
  { value: 'INVESTIGATION_RECORD', label: 'Investigation record' },
  { value: 'WITNESS_STATEMENT', label: 'Witness statement' },
  { value: 'CHARGE_SHEET', label: 'Charge sheet' },
  { value: 'COURT_FILING', label: 'Court filing' },
  { value: 'EVIDENCE_RECORD', label: 'Evidence record' },
  { value: 'FORENSIC_REPORT', label: 'Forensic report' },
  { value: 'LEGAL_NOTICE', label: 'Legal notice' },
  { value: 'JUDGMENT', label: 'Judgment' },
  { value: 'MEMO', label: 'Memo' },
  { value: 'OTHER', label: 'Other' },
]

export const DOCUMENT_TYPE_LABELS = Object.fromEntries(
  DOCUMENT_TYPES.map((item) => [item.value, item.label]),
)

export const USER_STATUS_LABELS = {
  ACTIVE: 'Active',
  INVITED: 'Invited',
  DISABLED: 'Disabled',
}
