import { cn } from '../lib/cn.js'

export function Skeleton({ className = '' }) {
  return <span aria-hidden="true" className={cn('block animate-pulse rounded-control bg-surface-hover', className)} />
}
