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

export async function search({ q, caseId, type, classification, from, to, page = 0, size = 20, sort } = {}) {
  const { data } = await api.get('/search', {
    params: compactParams({ q, caseId, type, classification, from, to, page, size, sort }),
  })
  return data
}
