import { cn } from '../lib/cn.js'

export function Card({
  title,
  description,
  actions,
  children,
  className = '',
  bodyClassName = '',
  as: TagName = 'section',
  ...props
}) {
  const hasHeader = Boolean(title || description || actions)

  return (
    <TagName
      className={cn(
        'rounded-card border border-border bg-gradient-to-b from-surface-top to-surface-bottom p-5 shadow-card',
        className,
      )}
      {...props}
    >
      {hasHeader ? (
        <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
          <div className="min-w-0">
            {title ? <h2 className="text-card-title font-semibold text-text">{title}</h2> : null}
            {description ? <p className="mt-1 text-small text-text-muted">{description}</p> : null}
          </div>
          {actions ? <div className="flex flex-wrap items-center gap-2">{actions}</div> : null}
        </div>
      ) : null}
      <div className={bodyClassName}>{children}</div>
    </TagName>
  )
}
