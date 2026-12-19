import { AxiosError } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from './client.js'
import { subscribeApiEvents } from './events.js'
import { clearSession, getToken, saveSession } from '../lib/session.js'

const originalAdapter = api.defaults.adapter

function rejectWith(status, data) {
  api.defaults.adapter = async (config) => {
    const response = { status, data, headers: {}, config, statusText: 'Error' }
    throw new AxiosError(data?.message ?? 'Request failed', 'ERR_BAD_REQUEST', config, null, response)
  }
}

describe('api client', () => {
  beforeEach(() => {
    clearSession()
  })

  afterEach(() => {
    api.defaults.adapter = originalAdapter
  })

  it('attaches the bearer token from the session', async () => {
    saveSession({ token: 'test-jwt' })
    let seenAuthorization = null
    api.defaults.adapter = async (config) => {
      seenAuthorization = config.headers.get('Authorization')
      return { status: 200, data: { ok: true }, headers: {}, config, statusText: 'OK' }
    }

    await api.get('/cases')

    expect(seenAuthorization).toBe('Bearer test-jwt')
  })

  it('clears the session and emits unauthorized on 401', async () => {
    saveSession({ token: 'test-jwt' })
    rejectWith(401, { status: 401, message: 'Not authenticated' })
    const listener = vi.fn()
    const unsubscribe = subscribeApiEvents(listener)

    await expect(api.get('/cases')).rejects.toMatchObject({
      status: 401,
      message: 'Not authenticated',
    })
    unsubscribe()

    expect(getToken()).toBeNull()
    expect(listener).toHaveBeenCalledWith({ type: 'unauthorized', detail: undefined })
  })

  it('emits legal-required on 403 LEGAL_ACCEPTANCE_REQUIRED', async () => {
    saveSession({ token: 'test-jwt' })
    rejectWith(403, { status: 403, message: 'Legal acceptance required', code: 'LEGAL_ACCEPTANCE_REQUIRED' })
    const listener = vi.fn()
    const unsubscribe = subscribeApiEvents(listener)

    await expect(api.get('/cases')).rejects.toMatchObject({
      status: 403,
      code: 'LEGAL_ACCEPTANCE_REQUIRED',
    })
    unsubscribe()

    expect(listener).toHaveBeenCalledWith({ type: 'legal-required', detail: undefined })
  })

  it('emits forbidden on any other 403', async () => {
    rejectWith(403, { status: 403, message: 'Forbidden' })
    const listener = vi.fn()
    const unsubscribe = subscribeApiEvents(listener)

    await expect(api.get('/cases/1')).rejects.toMatchObject({ status: 403 })
    unsubscribe()

    expect(listener).toHaveBeenCalledWith({ type: 'forbidden', detail: undefined })
  })

  it('does not redirect on login errors such as a locked account', async () => {
    rejectWith(403, { status: 403, message: 'Account locked', code: 'ACCOUNT_LOCKED' })
    const listener = vi.fn()
    const unsubscribe = subscribeApiEvents(listener)

    await expect(api.post('/auth/login', { identifier: 'a', password: 'b' })).rejects.toMatchObject({
      status: 403,
      code: 'ACCOUNT_LOCKED',
    })
    unsubscribe()

    expect(listener).not.toHaveBeenCalled()
  })
})
