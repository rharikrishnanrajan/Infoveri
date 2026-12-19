import * as Dialog from '@radix-ui/react-dialog'
import { Link, useLocation } from 'react-router-dom'
import { LogOut, X } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { MORE_SHEET_ITEMS, canSeeNavItem, matchesNavItem } from '../lib/navigation.js'
import { LegalLinks } from './LegalLinks.jsx'

export function MoreSheet({ open, onOpenChange, permissions, onLogout }) {
  const { pathname } = useLocation()
  const items = MORE_SHEET_ITEMS.filter((item) => canSeeNavItem(permissions, item))

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-50 bg-bg/80 md:hidden" />
        <Dialog.Content className="fixed inset-x-0 bottom-0 z-50 max-h-[85vh] overflow-y-auto rounded-t-card border-t border-border bg-gradient-to-b from-surface-top to-surface-bottom p-5 pb-[calc(1.25rem+env(safe-area-inset-bottom))] shadow-card focus:outline-none md:hidden">
          <div className="flex items-center justify-between gap-3">
            <Dialog.Title className="text-card-title font-semibold text-text">More</Dialog.Title>
            <Dialog.Close asChild>
              <button
                type="button"
                aria-label="Close menu"
                className="-m-2 inline-flex size-11 items-center justify-center rounded-control text-text-muted hover:bg-surface-hover hover:text-text"
              >
                <X className="size-5" aria-hidden="true" />
              </button>
            </Dialog.Close>
          </div>
          <Dialog.Description className="sr-only">
            Navigation, legal links and sign out.
          </Dialog.Description>

          <nav aria-label="More navigation" className="mt-4 flex flex-col gap-1">
            {items.map((item) => {
              const Icon = item.icon
              const active = matchesNavItem(pathname, item)
              return (
                <Link
                  key={item.key}
                  to={item.to}
                  onClick={() => onOpenChange(false)}
                  aria-current={active ? 'page' : undefined}
                  className={cn(
                    'flex min-h-11 items-center gap-3 rounded-nav px-3 py-2 text-body',
                    active ? 'bg-purple font-semibold text-text' : 'text-text hover:bg-surface-hover',
                  )}
                >
                  <Icon className="size-5 shrink-0" aria-hidden="true" />
                  {item.label}
                </Link>
              )
            })}
          </nav>

          <div className="mt-4 border-t border-border pt-4">
            <LegalLinks className="px-3" />
          </div>

          <div className="mt-3">
            <button
              type="button"
              onClick={() => {
                onOpenChange(false)
                onLogout?.()
              }}
              className="flex min-h-11 w-full items-center gap-3 rounded-nav px-3 py-2 text-left text-body font-semibold text-danger hover:bg-logout-hover"
            >
              <LogOut className="size-5 shrink-0" aria-hidden="true" />
              Log out
            </button>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
