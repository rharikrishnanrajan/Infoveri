import { useId } from 'react'
import { inputClassName } from '../lib/ui.js'
import { Field } from './Field.jsx'

export function Textarea({
  ref,
  id,
  label,
  error,
  hint,
  className = '',
  wrapperClassName = '',
  rows = 4,
  ...props
}) {
  const generatedId = useId()
  const textareaId = id ?? generatedId

  return (
    <Field id={textareaId} label={label} error={error} hint={hint} className={wrapperClassName}>
      {({ describedBy, invalid }) => (
        <textarea
          ref={ref}
          id={textareaId}
          rows={rows}
          aria-invalid={invalid || undefined}
          className={inputClassName({ invalid, className: `resize-y ${className}` })}
          {...props}
          aria-describedby={describedBy}
        />
      )}
    </Field>
  )
}
