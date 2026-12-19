import { cn } from '../lib/cn.js'

export function PageHeader({ title, subtitle, actions, className = '' }) {
  return (
    <header className={cn('flex flex-col gap-4 md:flex-row md:items-start md:justify-between', className)}>
      <div className="min-w-0">
        <h1 className="text-page-title-mobile font-bold text-text md:text-page-title">{title}</h1>
        {subtitle ? <p className="mt-1 text-body text-text-muted">{subtitle}</p> : null}
      </div>
      {actions ? <div className="flex flex-wrap items-center gap-2">{actions}</div> : null}
    </header>
  )
}
