import { api } from './client.js'

export async function listRetentionPolicies() {
  const { data } = await api.get('/retention-policies')
  return data
}

export async function createRetentionPolicy(payload) {
  const { data } = await api.post('/retention-policies', payload)
  return data
}

export async function updateRetentionPolicy(policyId, payload) {
  const { data } = await api.put(`/retention-policies/${encodeURIComponent(policyId)}`, payload)
  return data
}

export async function setDocumentRetentionPolicy(documentId, { policyId }) {
  const { data } = await api.put(`/documents/${encodeURIComponent(documentId)}/retention-policy`, {
    policyId,
  })
  return data
}
