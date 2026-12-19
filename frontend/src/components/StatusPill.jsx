import { cn } from '../lib/cn.js'

const TONE_STYLES = {
  ok: 'bg-ok-bg text-ok-fg',
  warn: 'bg-warn-bg text-warn-fg',
  danger: 'bg-secret-bg text-secret-fg',
  neutral: 'bg-surface-hover text-text-muted',
}

const STATUS_CONFIG = {
  VERIFIED: { label: 'Verified', tone: 'ok' },
  SIGNED: { label: 'Signed', tone: 'ok' },
  ACTIVE: { label: 'Active', tone: 'ok' },
  APPROVED: { label: 'Approved', tone: 'ok' },
  PENDING: { label: 'Pending', tone: 'warn' },
  PENDING_APPROVAL: { label: 'Pending approval', tone: 'warn' },
  EXPIRING_SOON: { label: 'Expiring soon', tone: 'warn' },
  ON_HOLD: { label: 'On legal hold', tone: 'warn' },
  INVITED: { label: 'Invited', tone: 'warn' },
  REJECTED: { label: 'Rejected', tone: 'danger' },
  REVOKED: { label: 'Revoked', tone: 'danger' },
  DISABLED: { label: 'Disabled', tone: 'danger' },
  INVALID: { label: 'Invalid', tone: 'danger' },
  EXPIRED: { label: 'Expired', tone: 'neutral' },
  NOT_REQUESTED: { label: 'Not requested', tone: 'neutral' },
  ARCHIVED: { label: 'Archived', tone: 'neutral' },
  RELEASED: { label: 'Released', tone: 'neutral' },
}

function normalizeStatus(value) {
  return typeof value === 'string' ? value.trim().toUpperCase().replace(/[\s-]+/g, '_') : ''
}

function humanizeStatus(value) {
  if (typeof value !== 'string' || !value.trim()) return 'Unknown'
  const words = value.trim().toLowerCase().replace(/_/g, ' ')
  return words.charAt(0).toUpperCase() + words.slice(1)
}

export function StatusPill({ status, label, tone, className = '' }) {
  const key = normalizeStatus(status)
  const config = STATUS_CONFIG[key]
  const text = label ?? config?.label ?? humanizeStatus(status)
  const toneKey = tone ?? config?.tone ?? 'neutral'

  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full px-2.5 py-1 text-tag font-semibold whitespace-nowrap',
        TONE_STYLES[toneKey] ?? TONE_STYLES.neutral,
        className,
      )}
    >
      {text}
    </span>
  )
}
