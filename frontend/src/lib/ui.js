import { cn } from './cn.js'

const BUTTON_BASE =
  'inline-flex items-center justify-center gap-2 rounded-control font-semibold whitespace-nowrap disabled:cursor-not-allowed disabled:opacity-50'

const BUTTON_VARIANTS = {
  primary: 'bg-cyan text-bg shadow-primary hover:bg-cyan-hover',
  secondary: 'border border-border-btn bg-transparent text-text hover:bg-surface-hover',
  destructive: 'border border-danger/50 bg-transparent text-danger hover:bg-logout-hover',
}

const BUTTON_SIZES = {
  md: 'min-h-11 px-4 py-2.5 text-body',
  sm: 'h-9 px-3.5 py-2 text-small',
}

export function buttonClassName({ variant = 'primary', size = 'md', className = '' } = {}) {
  return cn(
    BUTTON_BASE,
    BUTTON_VARIANTS[variant] ?? BUTTON_VARIANTS.primary,
    BUTTON_SIZES[size] ?? BUTTON_SIZES.md,
    className,
  )
}

export function inputClassName({ invalid = false, className = '' } = {}) {
  return cn(
    'w-full rounded-control border bg-surface-nav px-3.5 py-3 text-body text-text placeholder:text-text-faint focus:outline-2 focus:outline-offset-2 focus:outline-cyan disabled:cursor-not-allowed disabled:opacity-60',
    invalid ? 'border-danger' : 'border-border-input',
    className,
  )
}
