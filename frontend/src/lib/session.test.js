import { beforeEach, describe, expect, it } from 'vitest'
import { clearSession, getSession, getToken, saveSession } from './session.js'

describe('session storage', () => {
  beforeEach(() => {
    clearSession()
    sessionStorage.clear()
  })

  it('keeps the session in memory and mirrors it in sessionStorage', () => {
    saveSession({ token: 'jwt-token', expiresAt: '2099-01-01T00:00:00Z' })

    expect(getToken()).toBe('jwt-token')
    expect(JSON.parse(sessionStorage.getItem('infoveri.auth'))).toEqual({
      token: 'jwt-token',
      expiresAt: '2099-01-01T00:00:00Z',
    })
    expect(localStorage.length).toBe(0)
  })

  it('clears the session from memory and sessionStorage', () => {
    saveSession({ token: 'jwt-token' })
    clearSession()

    expect(getSession()).toBeNull()
    expect(getToken()).toBeNull()
    expect(sessionStorage.getItem('infoveri.auth')).toBeNull()
  })

  it('treats an expired session as absent', () => {
    saveSession({ token: 'jwt-token', expiresAt: '2000-01-01T00:00:00Z' })

    expect(getToken()).toBeNull()
    expect(sessionStorage.getItem('infoveri.auth')).toBeNull()
  })

  it('rejects an empty token', () => {
    expect(() => saveSession({ token: '' })).toThrow()
  })
})
