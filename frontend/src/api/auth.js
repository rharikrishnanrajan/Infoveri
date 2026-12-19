import { api } from './client.js'

export async function login({ identifier, password }) {
  const { data } = await api.post('/auth/login', { identifier, password })
  return data
}

export async function getMe() {
  const { data } = await api.get('/auth/me')
  return data
}

export async function forgotPassword({ email }) {
  await api.post('/auth/forgot-password', { email })
}

export async function resetPassword({ token, newPassword }) {
  await api.post('/auth/reset-password', { token, newPassword })
}
