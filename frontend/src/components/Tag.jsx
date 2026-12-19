import { cn } from '../lib/cn.js'
import { CLASSIFICATION_LABELS } from '../lib/constants.js'

const CLASSIFICATION_STYLES = {
  SECRET: 'bg-secret-bg text-secret-fg',
  CONFIDENTIAL: 'bg-warn-bg text-warn-fg',
  PUBLIC: 'bg-ok-bg text-ok-fg',
}

function normalizeClassification(value) {
  return typeof value === 'string' ? value.trim().toUpperCase().replace(/\s+/g, '_') : ''
}

export function Tag({ classification, label, className = '' }) {
  const key = normalizeClassification(classification)
  const text = label ?? CLASSIFICATION_LABELS[key] ?? (classification || 'Unclassified')
  const tone = CLASSIFICATION_STYLES[key] ?? 'bg-surface-hover text-text-muted'

  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-tag font-semibold whitespace-nowrap',
        tone,
        className,
      )}
    >
      <span aria-hidden="true" className="size-1.5 rounded-full bg-current" />
      {text}
    </span>
  )
}
