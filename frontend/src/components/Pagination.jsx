import { ChevronLeft, ChevronRight } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { Button } from './Button.jsx'

export function Pagination({
  page = 0,
  totalPages = 0,
  totalElements = 0,
  pageSize = 20,
  onPageChange,
  className = '',
}) {
  if (!totalElements) return null

  const safeTotalPages = Math.max(totalPages, 1)
  const current = Math.min(Math.max(page, 0), safeTotalPages - 1)
  const start = current * pageSize + 1
  const end = Math.min((current + 1) * pageSize, totalElements)

  return (
    <nav
      aria-label="Pagination"
      className={cn('flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between', className)}
    >
      <p className="text-small text-text-muted">
        Showing {start}–{end} of {totalElements}
        {safeTotalPages > 1 ? ` · Page ${current + 1} of ${safeTotalPages}` : ''}
      </p>
      <div className="flex flex-row gap-2">
        <Button
          variant="secondary"
          className="flex-1 sm:flex-none"
          onClick={() => onPageChange?.(current - 1)}
          disabled={current <= 0}
        >
          <ChevronLeft className="size-4" aria-hidden="true" />
          Previous
        </Button>
        <Button
          variant="secondary"
          className="flex-1 sm:flex-none"
          onClick={() => onPageChange?.(current + 1)}
          disabled={current >= safeTotalPages - 1}
        >
          Next
          <ChevronRight className="size-4" aria-hidden="true" />
        </Button>
      </div>
    </nav>
  )
}
