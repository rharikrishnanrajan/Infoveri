import { Link, useLocation } from 'react-router-dom'
import { Menu } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { MOBILE_BOTTOM_ITEMS, canSeeNavItem, matchesNavItem } from '../lib/navigation.js'

export function BottomNav({ permissions, moreOpen = false, onOpenMore, className = '' }) {
  const { pathname } = useLocation()
  const items = MOBILE_BOTTOM_ITEMS.filter((item) => canSeeNavItem(permissions, item))

  return (
    <nav
      aria-label="Primary mobile navigation"
      className={cn(
        'fixed inset-x-0 bottom-0 z-40 border-t border-border bg-surface-nav pb-[env(safe-area-inset-bottom)] md:hidden',
        className,
      )}
    >
      <div className="flex items-stretch">
        {items.map((item) => {
          const Icon = item.icon
          const active = matchesNavItem(pathname, item)
          return (
            <Link
              key={item.key}
              to={item.to}
              aria-current={active ? 'page' : undefined}
              className={cn(
                'flex min-h-14 min-w-0 flex-1 flex-col items-center justify-center gap-0.5 py-1.5 text-tag leading-none font-semibold tracking-[-0.01em]',
                active ? 'text-cyan' : 'text-text-muted hover:text-text',
              )}
            >
              <Icon className="size-5 shrink-0" aria-hidden="true" />
              <span className="max-w-full">{item.mobileLabel ?? item.label}</span>
            </Link>
          )
        })}
        <button
          type="button"
          onClick={onOpenMore}
          aria-haspopup="dialog"
          aria-expanded={moreOpen}
          className={cn(
            'flex min-h-14 min-w-0 flex-1 flex-col items-center justify-center gap-0.5 py-1.5 text-tag leading-none font-semibold tracking-[-0.01em]',
            moreOpen ? 'text-cyan' : 'text-text-muted hover:text-text',
          )}
        >
          <Menu className="size-5 shrink-0" aria-hidden="true" />
          <span className="max-w-full">More</span>
        </button>
      </div>
    </nav>
  )
}
