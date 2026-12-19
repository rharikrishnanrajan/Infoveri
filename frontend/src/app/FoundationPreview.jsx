import { ShieldCheck } from 'lucide-react'
import { useAuth } from '../hooks/useAuth.js'

const SWATCHES = [
  { name: 'bg', className: 'bg-bg' },
  { name: 'purple', className: 'bg-purple' },
  { name: 'purple-bright', className: 'bg-purple-bright' },
  { name: 'cyan', className: 'bg-cyan' },
  { name: 'cyan-hover', className: 'bg-cyan-hover' },
  { name: 'surface-nav', className: 'bg-surface-nav' },
  { name: 'surface-hover', className: 'bg-surface-hover' },
  { name: 'border', className: 'bg-border' },
  { name: 'border-input', className: 'bg-border-input' },
  { name: 'border-btn', className: 'bg-border-btn' },
  { name: 'text-muted', className: 'bg-text-muted' },
  { name: 'text-faint', className: 'bg-text-faint' },
  { name: 'danger', className: 'bg-danger' },
  { name: 'warn', className: 'bg-warn' },
  { name: 'secret-bg', className: 'bg-secret-bg' },
  { name: 'warn-bg', className: 'bg-warn-bg' },
  { name: 'ok-bg', className: 'bg-ok-bg' },
]

// Temporary foundation preview for step 1 verification; replaced by real screens in later steps.
export default function FoundationPreview() {
  const { status } = useAuth()

  return (
    <main className="mx-auto min-h-screen w-full max-w-5xl px-4 py-6 md:px-10 md:pb-8 md:pt-5">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <span className="flex size-10 items-center justify-center rounded-nav bg-gradient-to-br from-purple to-purple-bright text-cyan">
            <ShieldCheck className="size-6" aria-hidden="true" />
          </span>
          <span className="text-xl font-bold tracking-tight">
            Info<span className="text-cyan">veri</span>
          </span>
        </div>
        <span className="rounded-full border border-border px-3 py-1 text-tag font-semibold tracking-wide text-text-muted uppercase">
          Step 1 foundation
        </span>
      </header>

      <section className="mt-8">
        <h1 className="text-page-title-mobile font-bold md:text-page-title">Foundation ready</h1>
        <p className="mt-2 max-w-2xl text-body text-text-muted">
          Theme tokens, Inter typeface, router, React Query provider, axios client and auth context
          are wired. Auth session status: <span className="font-semibold text-cyan">{status}</span>.
        </p>
      </section>

      <div className="mt-6 grid grid-cols-1 gap-3 md:grid-cols-2">
        <section className="rounded-card border border-border bg-gradient-to-b from-surface-top to-surface-bottom p-5 shadow-card">
          <h2 className="text-card-title font-semibold">Type scale</h2>
          <div className="mt-4 space-y-3">
            <p className="text-hero-mobile font-bold md:text-hero">Hero 46 / 30</p>
            <p className="text-stat font-bold">32</p>
            <p className="text-body">Body 14 px — Inter Variable, self-hosted</p>
            <p className="text-small text-text-muted">Small note 13 px — muted</p>
            <p className="font-mono text-small text-text-muted">a3f9…c21e</p>
          </div>
        </section>

        <section className="rounded-card border border-border bg-gradient-to-b from-surface-top to-surface-bottom p-5 shadow-card">
          <h2 className="text-card-title font-semibold">Color tokens</h2>
          <ul className="mt-4 grid grid-cols-2 gap-x-4 gap-y-2">
            {SWATCHES.map((swatch) => (
              <li key={swatch.name} className="flex items-center gap-2 text-tag text-text-muted">
                <span
                  aria-hidden="true"
                  className={`size-4 shrink-0 rounded-full border border-border ${swatch.className}`}
                />
                <span className="font-mono">{swatch.name}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>

      <footer className="mt-6 text-small text-text-faint">
        Temporary verification page. Replaced by the Infoveri layouts and screens.
      </footer>
    </main>
  )
}
