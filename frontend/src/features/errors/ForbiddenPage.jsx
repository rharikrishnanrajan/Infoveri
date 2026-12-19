import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert } from '../../components/Alert.jsx'
import { buttonClassName } from '../../lib/ui.js'

export default function ForbiddenPage() {
  const [showHint, setShowHint] = useState(false)

  return (
    <main className="flex min-h-screen flex-col items-center justify-center px-5 py-8">
      <section className="w-full max-w-md rounded-card border border-border bg-gradient-to-b from-surface-top to-surface-bottom p-6 text-center shadow-card sm:p-8">
        <p className="text-error-code font-bold text-cyan">403</p>
        <h1 className="mt-3 text-page-title-mobile font-bold text-text md:text-page-title">Access denied</h1>
        <p className="mt-2 text-body text-text-muted">This attempt has been logged.</p>

        <div className="mt-6 flex flex-row gap-2">
          <Link to="/" className={buttonClassName({ className: 'flex-1' })}>
            Dashboard
          </Link>
          <button
            type="button"
            onClick={() => setShowHint(true)}
            className={buttonClassName({ variant: 'secondary', className: 'flex-1' })}
          >
            Request access
          </button>
        </div>

        {showHint ? (
          <Alert tone="info" className="mt-4 text-left">
            Contact your administrator or the case lead officer to request access to this record.
          </Alert>
        ) : null}
      </section>
    </main>
  )
}
