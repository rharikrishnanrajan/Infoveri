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

export async function listCases({ q, status, page = 0, size = 20, sort } = {}) {
  const { data } = await api.get('/cases', {
    params: compactParams({ q, status, page, size, sort }),
  })
  return data
}

export async function createCase(payload) {
  const { data } = await api.post('/cases', payload)
  return data
}

export async function getCase(caseId) {
  const { data } = await api.get(`/cases/${encodeURIComponent(caseId)}`)
  return data
}

export async function listCaseMembers(caseId) {
  const { data } = await api.get(`/cases/${encodeURIComponent(caseId)}/members`)
  return data
}

export async function upsertCaseMember({ caseId, userId, access }) {
  const { data } = await api.put(
    `/cases/${encodeURIComponent(caseId)}/members/${encodeURIComponent(userId)}`,
    { access },
  )
  return data
}

export async function removeCaseMember({ caseId, userId }) {
  await api.delete(`/cases/${encodeURIComponent(caseId)}/members/${encodeURIComponent(userId)}`)
}

export async function listCaseDocuments(caseId, { page = 0, size = 10, sort } = {}) {
  const { data } = await api.get(`/cases/${encodeURIComponent(caseId)}/documents`, {
    params: compactParams({ page, size, sort }),
  })
  return data
}
