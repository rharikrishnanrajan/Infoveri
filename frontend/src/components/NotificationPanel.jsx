import * as Dialog from '@radix-ui/react-dialog'
import { useNavigate } from 'react-router-dom'
import { CheckCircle2, X } from 'lucide-react'
import { useQuery, useMutation } from '@tanstack/react-query'
import { cn } from '../lib/cn.js'
import { listNotifications, markNotificationRead, markAllNotificationsRead } from '../../api/notifications.js'

export function NotificationPanel({ open, onOpenChange, setHasUnread }) {
  const navigate = useNavigate()
  const { data: notifications = [], isLoading } = useQuery({
    queryKey: ['notifications'],
    queryFn: () => listNotifications().then((r) => (Array.isArray(r) ? r : r.content ?? [])),
  })

  const unreadCount = notifications.filter((n) => !n.read).length

  const readMutation = useMutation({
    mutationFn: (id) => markNotificationRead(id),
    onSuccess: () => {
      if (setHasUnread) setHasUnread(false)
    },
  })

  const readAllMutation = useMutation({
    mutationFn: () => markAllNotificationsRead(),
    onSuccess: () => {
      if (setHasUnread) setHasUnread(false)
    },
  })

  const handleMarkRead = (id) => {
    readMutation.mutate(id)
  }

  const handleMarkAllRead = () => {
    readAllMutation.mutate()
  }

  if (isLoading) {
    return null
  }

  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className="fixed inset-0 z-50 bg-black/40 backdrop-blur-sm" />
        <Dialog.Content
          className={cn(
            'fixed right-0 top-14 z-50 w-[420px] max-h-[90vh] overflow-y-auto border border-border bg-gradient-to-b from-surface-top to-surface-bottom shadow-card focus:outline-none',
          )}
        >
          <div className="flex items-center justify-between gap-3 px-4 py-3 border-b border-divider">
            <Dialog.Title className="text-card-title font-semibold text-text">Notifications</Dialog.Title>
            <button
              type="button"
              onClick={() => onOpenChange(false)}
              aria-label="Close notifications"
              className="-m-2 inline-flex size-10 items-center justify-center rounded-control text-text-muted hover:bg-surface-hover hover:text-text"
            >
              <X className="size-5" aria-hidden="true" />
            </button>
          </div>

          <div className="px-4 py-3">
            <div className="flex items-center justify-between">
              <p className="text-small text-text-muted">
                {unreadCount} unread{unreadCount === 1 ? '' : ''}
              </p>
              {unreadCount > 0 && (
                <button
                  type="button"
                  onClick={handleMarkAllRead}
                  disabled={readAllMutation.isPending}
                  className="text-small text-cyan underline decoration-cyan/40 hover:text-cyan-hover disabled:opacity-50"
                >
                  Mark all as read
                </button>
              )}
            </div>
          </div>

          <div className="divide-y divide-divider">
            {notifications.length === 0 ? (
              <div className="px-4 py-8 text-center">
                <p className="text-small text-text-muted">No notifications yet.</p>
              </div>
            ) : (
              notifications.map((notification) => (
                <div
                  key={notification.id}
                  className="px-4 py-3 flex items-start gap-3 cursor-pointer hover:bg-surface-hover transition-colors border-b border-divider/50 last:border-0"
                  onClick={() => {
                    onOpenChange(false)
                    if (!notification.read) handleMarkRead(notification.id)
                    if (notification.documentId) {
                      navigate(`/documents/${notification.documentId}`)
                    }
                  }}
                >
                  <div className={cn('mt-0.5 shrink-0 size-2 rounded-full', !notification.read ? 'bg-cyan' : 'bg-transparent border border-border')}>
                    {!notification.read && <span className="sr-only">Unread</span>}
                  </div>
                  <div className={cn('flex-1 min-w-0', !notification.read ? 'font-semibold text-text' : 'text-text-muted')}>
                    <p className="text-body leading-snug">{notification.title}</p>
                    <p className="mt-0.5 text-xs text-text-faint truncate">{notification.message}</p>
                  </div>
                  <div className="text-xs text-text-faint">
                    {new Date(notification.createdAt).toLocaleString()}
                  </div>
                  {!notification.read && (
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation()
                        handleMarkRead(notification.id)
                      }}
                      className="-m-1.5 inline-flex size-8 items-center justify-center rounded-control text-cyan hover:bg-cyan/10"
                      aria-label="Mark as read"
                    >
                      <CheckCircle2 className="size-4" aria-hidden="true" />
                    </button>
                  )}
                </div>
              ))
            )}
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}
