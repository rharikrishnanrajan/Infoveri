import { api } from './client.js'

export async function getLegalStatus() {
  const { data } = await api.get('/legal/status')
  return data
}

export async function acceptLegal({ termsVersion, privacyVersion }) {
  await api.post('/legal/accept', { termsVersion, privacyVersion })
}
