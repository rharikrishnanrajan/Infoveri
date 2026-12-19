import { api } from './client.js'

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

export async function createDocumentApproval(documentId, { reviewerId }) {
  const { data } = await api.post(`/documents/${encodeURIComponent(documentId)}/approvals`, {
    reviewerId,
  })
  return data
}
