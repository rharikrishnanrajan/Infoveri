import { cn } from '../../lib/cn.js'
import { LegalLinks } from '../../components/LegalLinks.jsx'
import { Logo } from '../../components/Logo.jsx'

export function AuthLayout({
  variant = 'centered',
  hero,
  children,
  showLogo = true,
  footer = true,
  className = '',
}) {
  if (variant === 'split') {
    return (
      <div className={cn('min-h-screen bg-bg md:grid md:min-h-screen md:grid-cols-2', className)}>
        <section className="flex flex-col justify-center bg-gradient-to-br from-purple to-bg px-5 pt-6 pb-5 md:px-12 md:py-12 lg:px-16">
          {hero}
        </section>
        <section className="flex flex-1 flex-col items-center justify-center px-5 py-8 md:px-10 md:py-12">
          <div className="w-full max-w-[400px]">{children}</div>
        </section>
      </div>
    )
  }

  return (
    <div
      className={cn(
        'flex min-h-screen flex-col items-center justify-center gap-6 px-5 py-8',
        className,
      )}
    >
      {showLogo ? <Logo size="md" /> : null}
      <main className="w-full max-w-[400px]">{children}</main>
      {footer ? <LegalLinks className="justify-center" /> : null}
    </div>
  )
}
