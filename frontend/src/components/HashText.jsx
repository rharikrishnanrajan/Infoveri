import { useEffect, useRef, useState } from 'react'
import { Check, Copy } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { shortenHash } from '../lib/formatters.js'

export function HashText({ hash, className = '', label = 'Copy full hash', full = false }) {
  const [copied, setCopied] = useState(false)
  const timeoutRef = useRef(null)

  useEffect(
    () => () => {
      clearTimeout(timeoutRef.current)
    },
    [],
  )

  async function handleCopy() {
    if (!hash || !navigator.clipboard?.writeText) return
    try {
      await navigator.clipboard.writeText(hash)
      setCopied(true)
      clearTimeout(timeoutRef.current)
      timeoutRef.current = setTimeout(() => setCopied(false), 2000)
    } catch {
      setCopied(false)
    }
  }

  return (
    <span className={cn('inline-flex max-w-full items-center gap-1', className)}>
      <span
        className={cn('font-mono text-small text-text-muted', full ? 'break-all' : '')}
        title={hash || undefined}
      >
        {full ? hash || '—' : shortenHash(hash)}
      </span>
      {hash ? (
        <button
          type="button"
          onClick={handleCopy}
          aria-label={copied ? 'Full hash copied' : label}
          title={copied ? 'Copied' : 'Copy full hash'}
          className="inline-flex size-9 shrink-0 items-center justify-center rounded-nav text-text-muted hover:bg-surface-hover hover:text-cyan"
        >
          {copied ? (
            <Check className="size-4 text-cyan" aria-hidden="true" />
          ) : (
            <Copy className="size-4" aria-hidden="true" />
          )}
        </button>
      ) : null}
      <span aria-live="polite" className="sr-only">
        {copied ? 'Full hash copied to clipboard' : ''}
      </span>
    </span>
  )
}
