import { Inbox } from 'lucide-react'
import { cn } from '../lib/cn.js'

export function EmptyState({ icon: Icon = Inbox, title, description, action, className = '' }) {
  return (
    <div
      className={cn(
        'flex flex-col items-center justify-center gap-2 rounded-card border border-dashed border-border-btn bg-surface-nav/40 px-5 py-8 text-center',
        className,
      )}
    >
      <span className="mb-1 inline-flex size-11 items-center justify-center rounded-full bg-surface-hover text-text-muted">
        <Icon className="size-5" aria-hidden="true" />
      </span>
      <h3 className="text-body font-semibold text-text">{title}</h3>
      {description ? <p className="max-w-md text-small text-text-muted">{description}</p> : null}
      {action ? <div className="mt-3 flex flex-wrap justify-center gap-2">{action}</div> : null}
    </div>
  )
}
