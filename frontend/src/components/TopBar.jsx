import { Bell } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { Logo } from './Logo.jsx'

function NotificationBell({ hasUnread, onOpenNotifications }) {
  return (
    <button
      type="button"
      onClick={onOpenNotifications}
      aria-label={hasUnread ? 'Notifications, unread' : 'Notifications'}
      className="relative inline-flex size-11 shrink-0 items-center justify-center rounded-control text-text-muted hover:bg-surface-hover hover:text-text"
    >
      <Bell className="size-5" aria-hidden="true" />
      {hasUnread ? (
        <span aria-hidden="true" className="absolute top-2.5 right-2.5 size-2 rounded-full bg-cyan" />
      ) : null}
    </button>
  )
}

export function TopBar({ pageTitle = 'Dashboard', hasUnread = false, onOpenNotifications, className = '' }) {
  return (
    <header
      className={cn(
        'sticky top-0 z-30 hidden border-b border-border bg-bg/95 backdrop-blur-sm md:block',
        className,
      )}
    >
      <div className="mx-auto flex h-14 w-full max-w-6xl items-center justify-between gap-4 px-10">
        <nav aria-label="Breadcrumb" className="min-w-0">
          <ol className="flex items-center gap-2 text-body">
            <li className="text-text-muted">Infoveri</li>
            <li aria-hidden="true" className="text-text-faint">
              /
            </li>
            <li aria-current="page" className="truncate font-semibold text-text">
              {pageTitle}
            </li>
          </ol>
        </nav>
        <NotificationBell hasUnread={hasUnread} onOpenNotifications={onOpenNotifications} />
      </div>
    </header>
  )
}

export function MobileTopBar({ hasUnread = false, onOpenNotifications, className = '' }) {
  return (
    <header
      className={cn(
        'sticky top-0 z-30 flex h-14 items-center justify-between border-b border-border bg-surface-nav px-4 md:hidden',
        className,
      )}
    >
      <Logo size="sm" />
      <NotificationBell hasUnread={hasUnread} onOpenNotifications={onOpenNotifications} />
    </header>
  )
}
