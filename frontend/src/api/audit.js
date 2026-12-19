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

export async function listAudit({ userId, action, caseId, from, to, page = 0, size = 20 } = {}) {
  const { data } = await api.get('/audit', {
    params: compactParams({ userId, action, caseId, from, to, page, size }),
  })
  return data
}

export async function verifyAudit() {
  const { data } = await api.get('/audit/verify')
  return data
}
