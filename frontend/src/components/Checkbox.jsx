import { useId } from 'react'
import { cn } from '../lib/cn.js'

export function Checkbox({
  ref,
  id,
  label,
  error,
  hint,
  className = '',
  wrapperClassName = '',
  ...props
}) {
  const generatedId = useId()
  const inputId = id ?? generatedId
  const errorId = error ? `${inputId}-error` : null
  const hintId = hint && !error ? `${inputId}-hint` : null
  const describedBy = [errorId, hintId].filter(Boolean).join(' ') || undefined

  return (
    <div className={cn('flex w-full flex-col gap-1.5', wrapperClassName)}>
      <div className="flex items-start gap-2.5">
        <input
          ref={ref}
          id={inputId}
          type="checkbox"
          aria-invalid={error ? true : undefined}
          className={cn('mt-0.5 size-[18px] shrink-0 accent-cyan', className)}
          {...props}
          aria-describedby={describedBy}
        />
        <label htmlFor={inputId} className="text-body text-text">
          {label}
        </label>
      </div>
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
