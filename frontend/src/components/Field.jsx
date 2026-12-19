import { cn } from '../lib/cn.js'

export function Field({ id, label, error, hint, className = '', children }) {
  const errorId = error ? `${id}-error` : null
  const hintId = hint && !error ? `${id}-hint` : null
  const describedBy = [errorId, hintId].filter(Boolean).join(' ') || undefined
  const invalid = Boolean(error)

  return (
    <div className={cn('flex w-full flex-col gap-1.5', className)}>
      <label htmlFor={id} className="text-body font-semibold text-text">
        {label}
      </label>
      {children({ describedBy, invalid })}
      {hintId ? (
        <p id={hintId} className="text-small text-text-muted">
          {hint}
        </p>
      ) : null}
      {errorId ? (
        <p id={errorId} role="alert" className="text-small text-danger">
          {error}
        </p>
      ) : null}
    </div>
  )
}
