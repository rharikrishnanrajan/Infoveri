import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth.js'
import { currentPath, resolveReturnPath } from '../features/auth/returnPath.js'
import { AppShell } from './layouts/AppShell.jsx'
import { LoadingScreen } from './layouts/LoadingScreen.jsx'

export function RequireAuth() {
  const { status, isAuthenticated, legalAccepted } = useAuth()
  const location = useLocation()

  if (status === 'loading') return <LoadingScreen />
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: currentPath(location) }} />
  }
  if (!legalAccepted && location.pathname !== '/accept-terms') {
    return <Navigate to="/accept-terms" replace state={{ from: currentPath(location) }} />
  }
  return <Outlet />
}

export function RequireLegalAccepted() {
  const { legalAccepted } = useAuth()
  const location = useLocation()

  if (!legalAccepted) {
    return <Navigate to="/accept-terms" replace state={{ from: currentPath(location) }} />
  }
  return <Outlet />
}

export function AcceptTermsRoute() {
  const { status, isAuthenticated, legalAccepted } = useAuth()
  const location = useLocation()

  if (status === 'loading') return <LoadingScreen />
  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: '/accept-terms' }} />
  }
  if (legalAccepted) {
    return <Navigate to={resolveReturnPath(location.state?.from)} replace />
  }
  return <Outlet />
}

export function AppShellLayout() {
  const { user, logout } = useAuth()
  return (
    <AppShell user={user} onLogout={logout}>
      <Outlet />
    </AppShell>
  )
}
