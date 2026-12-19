import { api } from './client.js'

export async function getSharedWithMe() {
  const { data } = await api.get('/shares/with-me')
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
