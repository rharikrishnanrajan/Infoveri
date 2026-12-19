import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { AlertTriangle, CheckCircle2, Info, X } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { ToastContext } from './toastContext.js'

const TONE_CONFIG = {
  success: { icon: CheckCircle2, color: 'text-cyan' },
  error: { icon: AlertTriangle, color: 'text-danger' },
  warning: { icon: AlertTriangle, color: 'text-warn' },
  info: { icon: Info, color: 'text-cyan' },
}

export function Toast({ toast, onDismiss }) {
  const config = TONE_CONFIG[toast.tone] ?? TONE_CONFIG.info
  const Icon = config.icon

  return (
    <div
      role={toast.tone === 'error' ? 'alert' : 'status'}
      className="pointer-events-auto flex items-start gap-3 rounded-card border border-border bg-surface-top p-4 shadow-card"
    >
      <Icon className={cn('mt-0.5 size-5 shrink-0', config.color)} aria-hidden="true" />
      <div className="min-w-0 flex-1">
        <p className="text-body font-semibold text-text">{toast.title}</p>
        {toast.description ? <p className="mt-0.5 text-small text-text-muted">{toast.description}</p> : null}
      </div>
      <button
        type="button"
        onClick={() => onDismiss(toast.id)}
        aria-label="Dismiss notification"
        className="-m-2 inline-flex size-9 shrink-0 items-center justify-center rounded-control text-text-muted hover:bg-surface-hover hover:text-text"
      >
        <X className="size-4" aria-hidden="true" />
      </button>
    </div>
  )
}

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])
  const nextId = useRef(0)
  const timers = useRef(new Map())

  const dismiss = useCallback((id) => {
    const timer = timers.current.get(id)
    if (timer) {
      clearTimeout(timer)
      timers.current.delete(id)
    }
    setToasts((current) => current.filter((item) => item.id !== id))
  }, [])

  const toast = useCallback(
    (input) => {
      const id = (nextId.current += 1)
      const item = {
        id,
        tone: input?.tone ?? 'info',
        title: input?.title ?? '',
        description: input?.description,
        duration: input?.duration ?? 5000,
      }
      setToasts((current) => [...current, item])
      if (item.duration > 0) {
        const timer = setTimeout(() => dismiss(id), item.duration)
        timers.current.set(id, timer)
      }
      return id
    },
    [dismiss],
  )

  useEffect(
    () => () => {
      for (const timer of timers.current.values()) clearTimeout(timer)
      timers.current.clear()
    },
    [],
  )

  const value = useMemo(() => ({ toast, dismiss }), [toast, dismiss])

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div
        className="pointer-events-none fixed inset-x-4 bottom-20 z-[60] flex flex-col gap-2 sm:inset-x-auto sm:right-4 sm:bottom-4 sm:w-96"
        aria-live="polite"
      >
        {toasts.map((item) => (
          <Toast key={item.id} toast={item} onDismiss={dismiss} />
        ))}
      </div>
    </ToastContext.Provider>
  )
}
