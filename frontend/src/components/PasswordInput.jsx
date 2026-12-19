import { useId, useState } from 'react'
import { Eye, EyeOff } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { inputClassName } from '../lib/ui.js'
import { Field } from './Field.jsx'

export function PasswordInput({
  ref,
  id,
  label,
  error,
  hint,
  className = '',
  wrapperClassName = '',
  autoComplete = 'current-password',
  ...props
}) {
  const generatedId = useId()
  const inputId = id ?? generatedId
  const [visible, setVisible] = useState(false)

  return (
    <Field id={inputId} label={label} error={error} hint={hint} className={wrapperClassName}>
      {({ describedBy, invalid }) => (
        <span className="relative block w-full">
          <input
            ref={ref}
            id={inputId}
            type={visible ? 'text' : 'password'}
            autoComplete={autoComplete}
            aria-invalid={invalid || undefined}
            className={cn(inputClassName({ invalid }), 'pr-12', className)}
            {...props}
            aria-describedby={describedBy}
          />
          <button
            type="button"
            onClick={() => setVisible((value) => !value)}
            aria-label={visible ? 'Hide password' : 'Show password'}
            aria-pressed={visible}
            className="absolute top-1/2 right-1.5 inline-flex size-10 -translate-y-1/2 items-center justify-center rounded-nav text-text-muted hover:bg-surface-hover hover:text-text"
          >
            {visible ? (
              <EyeOff className="size-4" aria-hidden="true" />
            ) : (
              <Eye className="size-4" aria-hidden="true" />
            )}
          </button>
        </span>
      )}
    </Field>
  )
}
