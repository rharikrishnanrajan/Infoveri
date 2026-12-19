import { ACCESS_LEVELS, ROLE_NAMES } from './constants.js'

export function rolePermissions(role) {
  return {
    role: role ?? null,
    canCreateCase: Boolean(role) && role !== ROLE_NAMES.AUDITOR,
    canApprove: [ROLE_NAMES.ADMIN, ROLE_NAMES.PROSECUTOR, ROLE_NAMES.COURT_CLERK].includes(role),
    canViewAudit: [ROLE_NAMES.ADMIN, ROLE_NAMES.AUDITOR].includes(role),
    canViewReports: [ROLE_NAMES.ADMIN, ROLE_NAMES.AUDITOR].includes(role),
    canManageUsers: role === ROLE_NAMES.ADMIN,
    canManageRetention: role === ROLE_NAMES.ADMIN,
    canManageDepartments: role === ROLE_NAMES.ADMIN,
  }
}

export function casePermissions(accessLevel) {
  const level = Object.values(ACCESS_LEVELS).includes(accessLevel) ? accessLevel : null
  return {
    accessLevel: level,
    canViewCase: Boolean(level),
    canComment: [ACCESS_LEVELS.COMMENT, ACCESS_LEVELS.UPLOAD, ACCESS_LEVELS.EDIT].includes(level),
    canUpload: [ACCESS_LEVELS.UPLOAD, ACCESS_LEVELS.EDIT].includes(level),
    canEdit: level === ACCESS_LEVELS.EDIT,
    canManageMembers: level === ACCESS_LEVELS.EDIT,
    canShare: level === ACCESS_LEVELS.EDIT,
    canManageLegalHold: level === ACCESS_LEVELS.EDIT,
    canRequestApproval: level === ACCESS_LEVELS.EDIT,
  }
}
