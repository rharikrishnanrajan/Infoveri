import { ArrowDown, ArrowUp, ArrowUpDown, RotateCw } from 'lucide-react'
import { cn } from '../lib/cn.js'
import { Button } from './Button.jsx'
import { EmptyState } from './EmptyState.jsx'
import { Skeleton } from './Skeleton.jsx'

function SortIcon({ direction }) {
  if (direction === 'asc') return <ArrowUp className="size-3.5" aria-hidden="true" />
  if (direction === 'desc') return <ArrowDown className="size-3.5" aria-hidden="true" />
  return <ArrowUpDown className="size-3.5" aria-hidden="true" />
}

export function DataTable({
  columns,
  rows = [],
  getRowKey,
  isLoading = false,
  skeletonRows = 5,
  emptyTitle = 'No results',
  emptyMessage,
  emptyAction,
  error = null,
  onRetry,
  sort = null,
  onSortChange,
  caption,
  className = '',
}) {
  const safeRows = Array.isArray(rows) ? rows : []
  const columnCount = Math.max(columns.length, 1)
  const showEmpty = !isLoading && !error && safeRows.length === 0

  if (error) {
    return (
      <div
        role="alert"
        className={cn(
          'flex flex-col gap-3 rounded-card border border-danger/40 bg-surface-nav p-5 text-body text-text sm:flex-row sm:items-center sm:justify-between',
          className,
        )}
      >
        <p>{typeof error === 'string' ? error : error.message || 'Something went wrong while loading this table.'}</p>
        {onRetry ? (
          <Button variant="secondary" size="sm" onClick={onRetry} className="self-start sm:self-auto">
            <RotateCw className="size-4" aria-hidden="true" />
            Try again
          </Button>
        ) : null}
      </div>
    )
  }

  return (
    <div className={cn('w-full min-w-0', className)}>
      <table className="w-full border-collapse text-left">
        {caption ? <caption className="sr-only">{caption}</caption> : null}
        <thead className="hidden md:table-header-group">
          <tr>
            {columns.map((column) => {
              const sortField = column.sortKey ?? column.key
              const activeSort = sort && sort.field === sortField ? sort.direction : null
              const canSort = Boolean(column.sortable && onSortChange)
              return (
                <th
                  key={column.key}
                  scope="col"
                  aria-sort={
                    canSort
                      ? activeSort === 'asc'
                        ? 'ascending'
                        : activeSort === 'desc'
                          ? 'descending'
                          : 'none'
                      : undefined
                  }
                  className={cn(
                    'border-b border-divider px-3 py-3 text-table-head font-semibold tracking-[0.04em] text-text-muted uppercase',
                    column.className,
                  )}
                >
                  {canSort ? (
                    <button
                      type="button"
                      onClick={() => onSortChange(sortField, activeSort === 'asc' ? 'desc' : 'asc')}
                      className="inline-flex items-center gap-1.5 text-table-head font-semibold tracking-[0.04em] uppercase hover:text-text"
                    >
                      {column.header}
                      <SortIcon direction={activeSort} />
                    </button>
                  ) : (
                    column.header
                  )}
                </th>
              )
            })}
          </tr>
        </thead>
        <tbody className="block md:table-row-group">
          {isLoading
            ? Array.from({ length: skeletonRows }, (_, rowIndex) => (
                <tr key={`skeleton-${rowIndex}`} className="block border-b border-divider py-3 md:table-row md:py-0">
                  {columns.map((column) => (
                    <td key={column.key} className="block px-0 py-1.5 md:table-cell md:px-3 md:py-3.5">
                      <Skeleton className="h-4 w-full max-w-36 md:max-w-none" />
                    </td>
                  ))}
                </tr>
              ))
            : null}

          {showEmpty ? (
            <tr className="block md:table-row">
              <td colSpan={columnCount} className="block px-0 py-2 md:table-cell md:px-0 md:py-4">
                <EmptyState title={emptyTitle} description={emptyMessage} action={emptyAction} />
              </td>
            </tr>
          ) : null}

          {!isLoading && !showEmpty
            ? safeRows.map((row, rowIndex) => (
                <tr
                  key={getRowKey ? getRowKey(row, rowIndex) : (row.id ?? rowIndex)}
                  className="block border-b border-divider py-3 last:border-b-0 hover:bg-surface-hover md:table-row md:py-0"
                >
                  {columns.map((column) => {
                    const value = column.render ? column.render(row) : row[column.key]
                    return (
                      <td
                        key={column.key}
                        className={cn(
                          'grid grid-cols-[minmax(5.25rem,auto)_minmax(0,1fr)] items-start gap-3 px-0 py-1.5 align-top text-body text-text md:table-cell md:px-3 md:py-3.5',
                          column.className,
                        )}
                      >
                        <span className="pt-0.5 text-table-head font-semibold tracking-[0.04em] text-text-muted uppercase md:hidden">
                          {column.header}
                        </span>
                        <div className="min-w-0 justify-self-end text-right md:text-left">{value}</div>
                      </td>
                    )
                  })}
                </tr>
              ))
            : null}
        </tbody>
      </table>
    </div>
  )
}
