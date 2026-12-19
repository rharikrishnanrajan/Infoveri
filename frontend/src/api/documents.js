import { api } from './client.js'

function compactParams(params) {
  const result = {}
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') {
      result[key] = value
    }
  }
  return result
}

export async function uploadDocument({ caseId, docType, title, classification, tags, retentionPolicyId, file }) {
  const metadata = { caseId, docType, title, classification, tags, retentionPolicyId }
  const formData = new FormData()
  formData.append('metadata', new Blob([JSON.stringify(metadata)], { type: 'application/json' }))
  formData.append('file', file)
  const { data } = await api.post('/documents', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
  return data
}

export async function getDocument(documentId) {
  const { data } = await api.get(`/documents/${encodeURIComponent(documentId)}`)
  return data
}

export async function updateDocument(documentId, { title, docType, classification, tags }) {
  const { data } = await api.patch(`/documents/${encodeURIComponent(documentId)}`, {
    title,
    docType,
    classification,
    tags,
  })
  return data
}

export async function listDocumentVersions(documentId) {
  const { data } = await api.get(`/documents/${encodeURIComponent(documentId)}/versions`)
  return data
}

export async function uploadDocumentVersion(documentId, file) {
  const formData = new FormData()
  formData.append('file', file)
  const { data } = await api.post(
    `/documents/${encodeURIComponent(documentId)}/versions`,
    formData,
    { headers: { 'Content-Type': 'multipart/form-data' } },
  )
  return data
}

export async function downloadDocumentVersion(documentId, versionId) {
  const { data } = await api.get(
    `/documents/${encodeURIComponent(documentId)}/versions/${encodeURIComponent(versionId)}/download`,
    { responseType: 'blob' },
  )
  return data
}

export async function verifyDocumentVersion(documentId, versionId) {
  const { data } = await api.post(
    `/documents/${encodeURIComponent(documentId)}/versions/${encodeURIComponent(versionId)}/verify`,
  )
  return data
}

export async function signDocumentVersion(documentId, versionId, { signatureBase64, algorithm }) {
  const { data } = await api.post(
    `/documents/${encodeURIComponent(documentId)}/versions/${encodeURIComponent(versionId)}/signature`,
    { signatureBase64, algorithm },
  )
  return data
}

export async function listDocumentComments(documentId) {
  const { data } = await api.get(`/documents/${encodeURIComponent(documentId)}/comments`)
  return data
}

export async function createDocumentComment(documentId, { body }) {
  const { data } = await api.post(`/documents/${encodeURIComponent(documentId)}/comments`, { body })
  return data
}

export async function createDocumentShare(documentId, { userId, access, expiresAt }) {
  const { data } = await api.post(`/documents/${encodeURIComponent(documentId)}/shares`, {
    userId,
    access,
    expiresAt,
  })
  return data
}

export async function listDocumentShares(documentId) {
  const { data } = await api.get(`/documents/${encodeURIComponent(documentId)}/shares`)
  return data
}

export async function revokeDocumentShare(documentId, shareId) {
  await api.delete(
    `/documents/${encodeURIComponent(documentId)}/shares/${encodeURIComponent(shareId)}`,
  )
}

export async function getSharedWithMe() {
  const { data } = await api.get('/shares/with-me')
  return data
}

export async function createDocumentApproval(documentId, { reviewerId }) {
  const { data } = await api.post(`/documents/${encodeURIComponent(documentId)}/approvals`, {
    reviewerId,
  })
  return data
}

export async function getPendingApprovals() {
  const { data } = await api.get('/approvals/pending')
  return data
}

export async function approveApproval(approvalId, { comment }) {
  const { data } = await api.post(`/approvals/${encodeURIComponent(approvalId)}/approve`, {
    comment,
  })
  return data
}

export async function rejectApproval(approvalId, { comment }) {
  const { data } = await api.post(`/approvals/${encodeURIComponent(approvalId)}/reject`, {
    comment,
  })
  return data
}

export async function placeLegalHold(documentId, { reason }) {
  const { data } = await api.post(`/documents/${encodeURIComponent(documentId)}/legal-hold`, {
    reason,
  })
  return data
}

export async function releaseLegalHold(documentId) {
  const { data } = await api.delete(`/documents/${encodeURIComponent(documentId)}/legal-hold`)
  return data
}

export async function getLegalHolds() {
  const { data } = await api.get('/legal-holds')
  return data
}

export async function setDocumentRetentionPolicy(documentId, { policyId }) {
  const { data } = await api.put(`/documents/${encodeURIComponent(documentId)}/retention-policy`, {
    policyId,
  })
  return data
}

export async function listCaseDocuments(caseId, { page = 0, size = 10, sort } = {}) {
  const { data } = await api.get(`/cases/${encodeURIComponent(caseId)}/documents`, {
    params: compactParams({ page, size, sort }),
  })
  return data
}

export async function getChainOfCustody(documentId) {
  const { data } = await api.get(`/documents/${encodeURIComponent(documentId)}/chain-of-custody`)
  return data
}
