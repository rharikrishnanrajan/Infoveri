import { Link, useLocation } from 'react-router-dom'
import { LogOut } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { formatRole, getInitials } from '../lib/formatters.js'
import {
  DOCUMENT_SUB_ITEMS,
  DOCUMENTS_NAV_ITEM,
  PROFILE_NAV_ITEM,
  SIDEBAR_AFTER_DOCUMENTS,
  SIDEBAR_BEFORE_DOCUMENTS,
  canSeeNavItem,
  matchesNavItem,
} from '../lib/navigation.js'
import { Logo } from './Logo.jsx'

function navItemClassName(active, sub = false) {
  return cn(
    'relative flex min-h-11 items-center gap-3 rounded-nav px-3 py-2 transition-none',
    sub ? 'text-small' : 'text-body',
    active
      ? 'bg-purple font-semibold text-text'
      : 'text-text-muted hover:bg-surface-hover hover:text-text',
  )
}

function SidebarNavLink({ item, pathname, sub = false }) {
  const active = matchesNavItem(pathname, item)
  const Icon = item.icon
  return (
    <Link
      to={item.to}
      aria-current={active ? 'page' : undefined}
      className={navItemClassName(active, sub)}
    >
      {active ? (
        <span
          aria-hidden="true"
          className="absolute top-1/2 left-0 h-6 w-[3px] -translate-y-1/2 rounded-full bg-cyan"
        />
      ) : null}
      <Icon className={cn('shrink-0', sub ? 'size-4' : 'size-5')} aria-hidden="true" />
      <span className="truncate">{item.label}</span>
    </Link>
  )
}

export function Sidebar({ user, permissions, onLogout }) {
  const { pathname } = useLocation()
  const beforeDocuments = SIDEBAR_BEFORE_DOCUMENTS.filter((item) => canSeeNavItem(permissions, item))
  const afterDocuments = SIDEBAR_AFTER_DOCUMENTS.filter((item) => canSeeNavItem(permissions, item))
  const usersName = user?.fullName ?? 'Signed in'

  return (
    <aside
      aria-label="Sidebar navigation"
      className="fixed inset-y-0 left-0 z-40 hidden w-[248px] flex-col border-r border-border bg-surface-nav md:flex"
    >
      <div className="flex h-16 shrink-0 items-center px-5">
        <Logo size="md" />
      </div>

      <nav aria-label="Main" className="flex flex-1 flex-col gap-1 overflow-y-auto px-3 py-2">
        {beforeDocuments.map((item) => (
          <SidebarNavLink key={item.key} item={item} pathname={pathname} />
        ))}

        <SidebarNavLink item={DOCUMENTS_NAV_ITEM} pathname={pathname} />
        <div className="mt-0.5 mb-1 ml-4 flex flex-col gap-1 border-l border-border pl-2">
          {DOCUMENT_SUB_ITEMS.filter((item) => canSeeNavItem(permissions, item)).map((item) => (
            <SidebarNavLink key={item.key} item={item} pathname={pathname} sub />
          ))}
        </div>

        {afterDocuments.map((item) => (
          <SidebarNavLink key={item.key} item={item} pathname={pathname} />
        ))}
      </nav>

      <div className="shrink-0 border-t border-border p-4">
        <div className="flex items-center gap-3">
          <span
            aria-hidden="true"
            className="inline-flex size-10 shrink-0 items-center justify-center rounded-full bg-purple text-body font-semibold text-text"
          >
            {getInitials(user?.fullName)}
          </span>
          <div className="min-w-0">
            <p className="truncate text-body font-semibold text-text">{usersName}</p>
            <p className="truncate text-small text-text-muted">{formatRole(user?.role)}</p>
          </div>
        </div>

        <div className="mt-3 flex flex-col gap-1">
          <SidebarNavLink item={PROFILE_NAV_ITEM} pathname={pathname} />
          <button
            type="button"
            onClick={onLogout}
            className="flex min-h-11 w-full items-center gap-3 rounded-nav px-3 py-2 text-left text-body text-danger hover:bg-logout-hover"
          >
            <LogOut className="size-5 shrink-0" aria-hidden="true" />
            Log out
          </button>
        </div>
      </div>
    </aside>
  )
}
