import { useId } from 'react'
import { ChevronDown } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { inputClassName } from '../lib/ui.js'
import { Field } from './Field.jsx'

export function Select({
  ref,
  id,
  label,
  error,
  hint,
  className = '',
  wrapperClassName = '',
  children,
  ...props
}) {
  const generatedId = useId()
  const selectId = id ?? generatedId

  return (
    <Field id={selectId} label={label} error={error} hint={hint} className={wrapperClassName}>
      {({ describedBy, invalid }) => (
        <span className="relative block w-full">
          <select
            ref={ref}
            id={selectId}
            aria-invalid={invalid || undefined}
            className={cn(inputClassName({ invalid }), 'appearance-none pr-10', className)}
            {...props}
            aria-describedby={describedBy}
          >
            {children}
          </select>
          <ChevronDown
            className="pointer-events-none absolute top-1/2 right-3.5 size-4 -translate-y-1/2 text-text-muted"
            aria-hidden="true"
          />
        </span>
      )}
    </Field>
  )
}
