import { Link } from 'react-router-dom'
import { buttonClassName } from '../../lib/ui.js'

export default function NotFoundPage() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center px-5 py-8">
      <section className="w-full max-w-md rounded-card border border-border bg-gradient-to-b from-surface-top to-surface-bottom p-6 text-center shadow-card sm:p-8">
        <p className="text-error-code font-bold text-cyan">404</p>
        <h1 className="mt-3 text-page-title-mobile font-bold text-text md:text-page-title">Page not found</h1>
        <p className="mt-2 text-body text-text-muted">
          The page you are looking for does not exist or has moved.
        </p>

        <div className="mt-6 flex flex-row gap-2">
          <Link to="/" className={buttonClassName({ className: 'flex-1' })}>
            Dashboard
          </Link>
          <Link to="/search" className={buttonClassName({ variant: 'secondary', className: 'flex-1' })}>
            Search
          </Link>
        </div>
      </section>
    </main>
  )
}
