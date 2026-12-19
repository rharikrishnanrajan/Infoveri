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

export async function getAuditCsv({ from, to } = {}) {
  const { data } = await api.get('/reports/audit.csv', {
    params: compactParams({ from, to }),
    responseType: 'blob',
  })
  return data
}
