import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { useLocation, useNavigate } from 'react-router-dom'
import { getMe, login as loginRequest } from '../../api/auth.js'
import { subscribeApiEvents } from '../../api/events.js'
import { getLegalStatus } from '../../api/legal.js'
import { clearSession, getSession, saveSession } from '../../lib/session.js'
import { AuthContext } from './authContext.js'

const AUTH_FREE_PATHS = new Set([
  '/login',
  '/forgot-password',
  '/reset-password',
  '/accept-terms',
  '/terms',
  '/privacy',
  '/403',
])

function anonymousState() {
  return { status: 'anonymous', user: null, legalAccepted: false }
}

export function AuthProvider({ children }) {
  const navigate = useNavigate()
  const location = useLocation()
  const queryClient = useQueryClient()
  const locationRef = useRef(location)
  const [state, setState] = useState(() =>
    getSession()
      ? { status: 'loading', user: null, legalAccepted: false }
      : anonymousState(),
  )

  useEffect(() => {
    locationRef.current = location
  }, [location])

  useEffect(
    () =>
      subscribeApiEvents(({ type }) => {
        const current = locationRef.current
        const currentPath = `${current.pathname}${current.search}${current.hash}`

        if (type === 'unauthorized') {
          setState(anonymousState())
          queryClient.clear()
          if (!AUTH_FREE_PATHS.has(current.pathname)) {
            navigate('/login', { replace: true, state: { from: currentPath } })
          }
        } else if (type === 'legal-required') {
          setState((previous) => ({ ...previous, legalAccepted: false }))
          if (current.pathname !== '/accept-terms') {
            navigate('/accept-terms', { replace: true, state: { from: currentPath } })
          }
        } else if (type === 'forbidden') {
          if (current.pathname !== '/403') {
            navigate('/403', { replace: true, state: { from: currentPath } })
          }
        }
      }),
    [navigate, queryClient],
  )

  useEffect(() => {
    if (!getSession()) return undefined

    let cancelled = false

    Promise.all([getMe(), getLegalStatus()])
      .then(([user, legal]) => {
        if (cancelled) return
        setState({
          status: 'authenticated',
          user,
          legalAccepted: Boolean(legal?.accepted),
        })
      })
      .catch(() => {
        if (cancelled) return
        clearSession()
        setState(anonymousState())
      })

    return () => {
      cancelled = true
    }
  }, [])

  const login = useCallback(
    async ({ identifier, password }) => {
      const data = await loginRequest({ identifier, password })
      saveSession({ token: data.token, expiresAt: data.expiresAt })
      queryClient.clear()
      setState({
        status: 'authenticated',
        user: data.user,
        legalAccepted: Boolean(data.legalAccepted),
      })
      return data
    },
    [queryClient],
  )

  const logout = useCallback(() => {
    clearSession()
    queryClient.clear()
    setState(anonymousState())
    navigate('/login', { replace: true })
  }, [navigate, queryClient])

  const refreshUser = useCallback(async () => {
    const user = await getMe()
    setState((previous) => ({ ...previous, user }))
    return user
  }, [])

  const refreshLegalStatus = useCallback(async () => {
    const legal = await getLegalStatus()
    const accepted = Boolean(legal?.accepted)
    setState((previous) => ({ ...previous, legalAccepted: accepted }))
    return legal
  }, [])

  const value = useMemo(
    () => ({
      status: state.status,
      user: state.user,
      legalAccepted: state.legalAccepted,
      isAuthenticated: state.status === 'authenticated',
      isLoading: state.status === 'loading',
      login,
      logout,
      refreshUser,
      refreshLegalStatus,
    }),
    [state, login, logout, refreshUser, refreshLegalStatus],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
