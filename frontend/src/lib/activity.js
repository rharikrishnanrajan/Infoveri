const ACTIVITY_VERBS = {
  LOGIN_SUCCESS: 'signed in',
  LOGOUT: 'signed out',
  PASSWORD_CHANGE: 'changed their password',
  TERMS_ACCEPTED: 'accepted the terms',
  CASE_CREATED: 'created case',
  CASE_UPDATED: 'updated case',
  CASE_MEMBER_ADDED: 'added a team member to',
  CASE_MEMBER_UPDATED: 'changed team access on',
  CASE_MEMBER_REMOVED: 'removed a team member from',
  DOCUMENT_CREATED: 'uploaded',
  DOCUMENT_UPDATED: 'updated details for',
  DOCUMENT_VERSION_UPLOADED: 'uploaded a new version of',
  DOCUMENT_DOWNLOADED: 'downloaded',
  DOCUMENT_VERIFIED: 'verified',
  INTEGRITY_CHECK_PASSED: 'verified',
  INTEGRITY_CHECK_FAILED: 'found an integrity failure in',
  DECRYPTION_FAILED: 'failed to decrypt',
  DOCUMENT_SIGNED: 'signed',
  DOCUMENT_SHARED: 'shared',
  DOCUMENT_SHARE_REVOKED: 'revoked a share on',
  DOCUMENT_COMMENT_ADDED: 'commented on',
  APPROVAL_REQUESTED: 'requested approval for',
  APPROVAL_APPROVED: 'approved',
  APPROVAL_REJECTED: 'rejected',
  LEGAL_HOLD_PLACED: 'placed a legal hold on',
  LEGAL_HOLD_RELEASED: 'released the legal hold on',
}

function isDocumentAction(action) {
  return (
    action.startsWith('DOCUMENT_') ||
    action.startsWith('APPROVAL_') ||
    action.startsWith('INTEGRITY_') ||
    action.startsWith('LEGAL_HOLD_') ||
    action === 'DECRYPTION_FAILED'
  )
}

function resolveTarget(activity) {
  const action = typeof activity.action === 'string' ? activity.action : ''
  if (action.startsWith('CASE_')) {
    const caseNumber = activity.details?.caseNumber
    return caseNumber ? String(caseNumber) : ''
  }
  if (isDocumentAction(action)) {
    const title = activity.documentTitle || activity.details?.title
    if (!title) return ''
    if (action === 'DOCUMENT_CREATED' || action === 'DOCUMENT_VERSION_UPLOADED') {
      const versionNo = activity.details?.versionNo ?? activity.details?.version
      return versionNo !== undefined && versionNo !== null ? `${title} v${versionNo}` : String(title)
    }
    return String(title)
  }
  return ''
}

export function describeActivity(activity) {
  if (!activity || typeof activity !== 'object') return ''
  const actor = activity.userFullName?.trim() || activity.userEmail?.trim() || 'Someone'
  const action = typeof activity.action === 'string' ? activity.action : ''
  const verb =
    ACTIVITY_VERBS[action] ?? (action ? action.toLowerCase().replace(/_/g, ' ') : 'made a change')
  const target = resolveTarget(activity)
  return target ? `${actor} ${verb} ${target}` : `${actor} ${verb}`
}

export function formatIntegrityStatus(status) {
  const key = typeof status === 'string' ? status.trim().toUpperCase() : ''
  if (key === 'VERIFIED') return '100% passed'
  if (key === 'PARTIAL') return 'Partial'
  if (key === 'FAILED') return 'Failed'
  if (key === 'UNVERIFIED') return 'Not checked'
  if (!key) return '—'
  return key.charAt(0) + key.slice(1).toLowerCase()
}
