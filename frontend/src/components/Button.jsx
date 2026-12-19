import { Loader2 } from 'lucide-react'
import { buttonClassName } from '../lib/ui.js'

export function Button({
  ref,
  variant = 'primary',
  size = 'md',
  loading = false,
  className = '',
  children,
  disabled = false,
  type = 'button',
  ...props
}) {
  return (
    <button
      ref={ref}
      type={type}
      className={buttonClassName({ variant, size, className })}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...props}
    >
      {loading ? <Loader2 className="size-4 animate-spin" aria-hidden="true" /> : null}
      {children}
    </button>
  )
}
