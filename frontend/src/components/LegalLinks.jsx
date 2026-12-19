import { Link } from 'react-router-dom'
import { cn } from '../lib/cn.js'

export function LegalLinks({ className = '', newTab = false, fullLabels = false, separator = true }) {
  const linkClassName = 'text-small text-text-muted hover:text-cyan'
  const linkProps = newTab ? { target: '_blank', rel: 'noreferrer' } : {}

  return (
    <nav aria-label="Legal" className={cn('flex flex-wrap items-center gap-2', className)}>
      <Link to="/terms" className={linkClassName} {...linkProps}>
        {fullLabels ? 'Terms and Conditions' : 'Terms'}
      </Link>
      {separator ? (
        <span aria-hidden="true" className="text-text-faint">
          ·
        </span>
      ) : null}
      <Link to="/privacy" className={linkClassName} {...linkProps}>
        {fullLabels ? 'Privacy Policy' : 'Privacy'}
      </Link>
    </nav>
  )
}
