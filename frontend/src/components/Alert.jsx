import { AlertTriangle, CheckCircle2, Info } from 'lucide-react'
import { cn } from '../lib/cn.js'

const TONES = {
  error: {
    icon: AlertTriangle,
    className: 'border-danger/40 bg-logout-hover text-text',
    iconClassName: 'text-danger',
  },
  warning: {
    icon: AlertTriangle,
    className: 'border-warn/40 bg-warn-bg text-warn-fg',
    iconClassName: 'text-warn-fg',
  },
  success: {
    icon: CheckCircle2,
    className: 'border-banner-border bg-ok-bg text-ok-fg',
    iconClassName: 'text-cyan',
  },
  info: {
    icon: Info,
    className: 'border-border bg-surface-nav text-text',
    iconClassName: 'text-cyan',
  },
}

export function Alert({ tone = 'error', title, children, className = '' }) {
  const config = TONES[tone] ?? TONES.info
  const Icon = config.icon
  const role = tone === 'error' || tone === 'warning' ? 'alert' : 'status'

  return (
    <div
      role={role}
      className={cn('flex items-start gap-2.5 rounded-control border px-3.5 py-3 text-body', config.className, className)}
    >
      <Icon className={cn('mt-0.5 size-4 shrink-0', config.iconClassName)} aria-hidden="true" />
      <div className="min-w-0 flex-1">
        {title ? <p className="font-semibold">{title}</p> : null}
        {children ? <div className={title ? 'mt-0.5 text-small' : 'text-small'}>{children}</div> : null}
      </div>
    </div>
  )
}
