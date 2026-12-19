import { Logo } from '../../components/Logo.jsx'

export function LoadingScreen() {
  return (
    <div className="loading-backdrop flex min-h-screen flex-col items-center justify-center px-5 py-8">
      <div className="flex flex-1 flex-col items-center justify-center text-center">
        <div className="loading-logo">
          <Logo size="loading" showWordmark={false} glow />
        </div>

        <p className="mt-5 font-bold tracking-tight">
          <span className="text-wordmark-mobile text-text md:text-wordmark">Info</span>
          <span className="text-wordmark-mobile text-cyan md:text-wordmark">veri</span>
        </p>
        <p className="mt-3 text-tag font-semibold tracking-loading text-text-muted uppercase">
          Secure document management
        </p>

        <div
          className="mt-8 h-1 w-60 max-w-full overflow-hidden rounded-full bg-surface-hover md:w-72"
          aria-hidden="true"
        >
          <div className="loading-bar-fill h-full w-[30%] rounded-full bg-gradient-to-r from-purple-bright to-cyan" />
        </div>

        <p role="status" aria-live="polite" className="mt-4 text-body text-text-muted">
          Verifying secure connection…
        </p>
      </div>

      <footer className="pb-1 text-center text-small text-text-faint">
        Encrypted storage · SHA-256 verified · Every action audited
      </footer>
    </div>
  )
}
