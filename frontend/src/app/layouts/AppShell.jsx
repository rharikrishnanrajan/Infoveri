import { useState } from 'react'
import { useLocation } from 'react-router-dom'
import { BottomNav } from '../../components/BottomNav.jsx'
import { MoreSheet } from '../../components/MoreSheet.jsx'
import { Sidebar } from '../../components/Sidebar.jsx'
import { MobileTopBar, TopBar } from '../../components/TopBar.jsx'
import { useAuth } from '../../hooks/useAuth.js'
import { usePermissions } from '../../hooks/usePermissions.js'
import { getPageTitle } from '../../lib/navigation.js'

export function AppShell({
  children,
  user: userOverride,
  permissions: permissionsOverride,
  onLogout,
  hasUnread = false,
  onOpenNotifications,
}) {
  const auth = useAuth()
  const location = useLocation()
  const [moreOpen, setMoreOpen] = useState(false)
  const computedPermissions = usePermissions()
  const permissions = permissionsOverride ?? computedPermissions
  const user = userOverride ?? auth.user
  const handleLogout = onLogout ?? auth.logout
  const pageTitle = getPageTitle(location.pathname)

  return (
    <div className="min-h-screen">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:absolute focus:top-4 focus:left-4 focus:z-[70] focus:rounded-control focus:bg-cyan focus:px-4 focus:py-2 focus:font-semibold focus:text-bg"
      >
        Skip to content
      </a>

      <Sidebar user={user} permissions={permissions} onLogout={handleLogout} />

      <div className="flex min-h-screen flex-col md:pl-[248px]">
        <TopBar
          pageTitle={pageTitle}
          hasUnread={hasUnread}
          onOpenNotifications={onOpenNotifications}
        />
        <MobileTopBar hasUnread={hasUnread} onOpenNotifications={onOpenNotifications} />
        <main
          id="main-content"
          className="mx-auto w-full max-w-6xl flex-1 px-4 pt-5 pb-24 md:px-10 md:pb-8"
        >
          {children}
        </main>
      </div>

      <BottomNav
        permissions={permissions}
        moreOpen={moreOpen}
        onOpenMore={() => setMoreOpen(true)}
      />
      <MoreSheet
        open={moreOpen}
        onOpenChange={setMoreOpen}
        permissions={permissions}
        onLogout={handleLogout}
      />
    </div>
  )
}
