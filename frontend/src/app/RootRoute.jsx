import { Outlet } from 'react-router-dom'
import { AuthProvider } from '../features/auth/AuthProvider.jsx'

export default function RootRoute() {
  return (
    <AuthProvider>
      <Outlet />
    </AuthProvider>
  )
}
