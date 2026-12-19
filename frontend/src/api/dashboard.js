import { api } from './client.js'

export async function getDashboard() {
  const { data } = await api.get('/dashboard')
  return data
}
