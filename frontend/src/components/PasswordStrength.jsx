import { cn } from '../lib/cn.js'
import { evaluatePasswordStrength } from '../lib/password.js'
import { PASSWORD_HINT } from '../lib/validation.js'

const TONE_CLASSES = {
  Weak: { text: 'text-danger', bar: 'bg-danger' },
  Fair: { text: 'text-warn', bar: 'bg-warn' },
  Good: { text: 'text-cyan', bar: 'bg-cyan' },
  Strong: { text: 'text-cyan', bar: 'bg-cyan' },
}

export function PasswordStrength({ password = '', showHint = true, className = '' }) {
  const strength = evaluatePasswordStrength(password)
  const hasValue = password.length > 0
  const tone = TONE_CLASSES[strength.label] ?? TONE_CLASSES.Weak

  return (
    <div className={cn('flex flex-col gap-1.5', className)}>
      {hasValue ? (
        <div className="flex items-center gap-3">
          <div className="flex flex-1 gap-1" aria-hidden="true">
            {[0, 1, 2, 3].map((segment) => (
              <span
                key={segment}
                className={cn(
                  'h-1 flex-1 rounded-full',
                  segment < strength.score ? tone.bar : 'bg-surface-hover',
                )}
              />
            ))}
          </div>
          <span aria-live="polite" className={cn('text-tag font-semibold', tone.text)}>
            {strength.label}
          </span>
        </div>
      ) : null}
      {showHint ? <p className="text-small text-text-muted">{PASSWORD_HINT}</p> : null}
    </div>
  )
}
