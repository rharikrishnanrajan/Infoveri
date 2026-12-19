import { useId } from 'react'
import { inputClassName } from '../lib/ui.js'
import { Field } from './Field.jsx'

export function Input({
  ref,
  id,
  label,
  error,
  hint,
  className = '',
  wrapperClassName = '',
  type = 'text',
  ...props
}) {
  const generatedId = useId()
  const inputId = id ?? generatedId

  return (
    <Field id={inputId} label={label} error={error} hint={hint} className={wrapperClassName}>
      {({ describedBy, invalid }) => (
        <input
          ref={ref}
          id={inputId}
          type={type}
          aria-invalid={invalid || undefined}
          className={inputClassName({ invalid, className })}
          {...props}
          aria-describedby={describedBy}
        />
      )}
    </Field>
  )
}
