import '@testing-library/jest-dom/vitest'
import { afterEach } from 'vitest'
import { cleanup } from '@testing-library/react'
import { clearSession } from '../lib/session.js'

// Tests talk to the relative /api path through MSW, avoiding cross-origin
// preflight handling in jsdom.
import.meta.env.VITE_API_BASE_URL = '/api'

afterEach(() => {
  cleanup()
  clearSession()
  sessionStorage.clear()
})
