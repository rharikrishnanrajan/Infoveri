const STORAGE_KEY = 'infoveri.auth'

function readFromStorage() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw)
    if (!parsed || typeof parsed.token !== 'string' || !parsed.token) return null
    return { token: parsed.token, expiresAt: parsed.expiresAt ?? null }
  } catch {
    return null
  }
}

function isExpired(session) {
  if (!session?.expiresAt) return false
  const expires = Date.parse(session.expiresAt)
  return Number.isFinite(expires) && expires <= Date.now()
}

let memorySession = readFromStorage()
if (memorySession && isExpired(memorySession)) {
  memorySession = null
  try {
    sessionStorage.removeItem(STORAGE_KEY)
  } catch {
    // Storage may be unavailable; the in-memory session is already cleared.
  }
}

export function getSession() {
  if (memorySession && isExpired(memorySession)) {
    clearSession()
  }
  return memorySession ? { ...memorySession } : null
}

export function getToken() {
  return getSession()?.token ?? null
}

export function saveSession({ token, expiresAt = null }) {
  if (typeof token !== 'string' || !token) {
    throw new Error('Cannot save an empty session token.')
  }
  memorySession = { token, expiresAt: expiresAt ?? null }
  try {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(memorySession))
  } catch {
    // Keep the in-memory session when session storage is unavailable.
  }
}

export function clearSession() {
  memorySession = null
  try {
    sessionStorage.removeItem(STORAGE_KEY)
  } catch {
    // Nothing else to clear.
  }
}
