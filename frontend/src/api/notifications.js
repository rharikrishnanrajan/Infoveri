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

export async function listNotifications({ unread } = {}) {
  const { data } = await api.get('/notifications', {
    params: compactParams({ unread }),
  })
  return data
}

export async function markNotificationRead(notificationId) {
  const { data } = await api.post(`/notifications/${encodeURIComponent(notificationId)}/read`)
  return data
}

export async function markAllNotificationsRead() {
  const { data } = await api.post('/notifications/read-all')
  return data
}
