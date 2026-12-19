import axios from 'axios'
import { clearSession, getToken } from '../lib/session.js'
import { toApiError } from './errors.js'
import { emitApiEvent } from './events.js'

const baseURL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/+$/, '')

const PUBLIC_AUTH_PATHS = ['/auth/login', '/auth/forgot-password', '/auth/reset-password']

function isPublicAuthRequest(url = '') {
  let path = url
  if (/^https?:\/\//i.test(url)) {
    try {
      path = new URL(url).pathname.replace(/^\/api(?=\/)/, '')
    } catch {
      path = url
    }
  }
  return PUBLIC_AUTH_PATHS.some((publicPath) => path === publicPath || path.startsWith(`${publicPath}?`))
}

export const api = axios.create({
  baseURL,
  timeout: 30000,
  headers: {
    Accept: 'application/json',
  },
})

api.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    if (typeof config.headers?.set === 'function') {
      config.headers.set('Authorization', `Bearer ${token}`)
    } else {
      config.headers = { ...config.headers, Authorization: `Bearer ${token}` }
    }
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status
    const url = error?.config?.url ?? ''
    const publicAuthRequest = isPublicAuthRequest(url)
    const apiError = toApiError(error)

    if (!publicAuthRequest) {
      if (status === 401) {
        clearSession()
        emitApiEvent('unauthorized')
      } else if (status === 403) {
        if (apiError.code === 'LEGAL_ACCEPTANCE_REQUIRED') {
          emitApiEvent('legal-required')
        } else {
          emitApiEvent('forbidden')
        }
      }
    }

    return Promise.reject(apiError)
  },
)

export default api
