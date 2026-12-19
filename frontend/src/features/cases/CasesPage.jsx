import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { DataTable } from '../../components/DataTable.jsx'
import { Input } from '../../components/Input.jsx'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Pagination } from '../../components/Pagination.jsx'
import { Select } from '../../components/Select.jsx'
import { Tag } from '../../components/Tag.jsx'
import { listCases } from '../../api/cases.js'
import { useDebounce } from '../../hooks/useDebounce.js'
import { usePermissions } from '../../hooks/usePermissions.js'
import { CASE_STATUS_LABELS } from '../../lib/constants.js'
import { buttonClassName } from '../../lib/ui.js'

const PAGE_SIZE = 10
const SORT_FIELDS = new Set(['caseNumber', 'title', 'status', 'classification'])

const CASE_COLUMNS = [
  {
    key: 'caseNumber',
    header: 'Case no.',
    sortable: true,
    render: (row) => (
      <Link
        to={`/cases/${row.id}`}
        className="font-semibold text-cyan underline underline-offset-2 hover:text-cyan-hover"
      >
        {row.caseNumber}
      </Link>
    ),
  },
  {
    key: 'title',
    header: 'Title',
    sortable: true,
    render: (row) => <span className="text-text">{row.title}</span>,
  },
  {
    key: 'officer',
    header: 'Officer',
    render: (row) => row.leadOfficer?.fullName ?? '—',
  },
  {
    key: 'status',
    header: 'Status',
    sortable: true,
    render: (row) => CASE_STATUS_LABELS[row.status] ?? row.status ?? '—',
  },
  {
    key: 'classification',
    header: 'Classification',
    sortable: true,
    render: (row) => <Tag classification={row.classification} />,
  },
]

function parseSort(sortParam) {
  if (!sortParam) return null
  const [field, rawDirection] = sortParam.split(',')
  if (!field || !SORT_FIELDS.has(field)) return null
  return { field, direction: rawDirection === 'asc' ? 'asc' : 'desc' }
}

export default function CasesPage() {
  const { canCreateCase } = usePermissions()
  const [searchParams, setSearchParams] = useSearchParams()

  const urlQ = searchParams.get('q') ?? ''
  const status = searchParams.get('status') ?? ''
  const rawPage = Number.parseInt(searchParams.get('page') ?? '0', 10)
  const page = Number.isFinite(rawPage) && rawPage > 0 ? rawPage : 0
  const sort = parseSort(searchParams.get('sort'))
  const sortParam = sort ? `${sort.field},${sort.direction}` : ''

  const [searchInput, setSearchInput] = useState(urlQ)
  const lastSetQRef = useRef(urlQ)

  const updateQuery = useCallback(
    (updates, { replace = false } = {}) => {
      setSearchParams(
        (previous) => {
          const next = new URLSearchParams(previous)
          for (const [key, value] of Object.entries(updates)) {
            if (value === null || value === undefined || value === '') next.delete(key)
            else next.set(key, String(value))
          }
          return next
        },
        { replace },
      )
    },
    [setSearchParams],
  )

  useEffect(() => {
    if (urlQ !== lastSetQRef.current) {
      lastSetQRef.current = urlQ
      setSearchInput(urlQ)
    }
  }, [urlQ])

  const debouncedSearch = useDebounce(searchInput, 300)

  useEffect(() => {
    const nextQ = debouncedSearch.trim()
    if (nextQ === lastSetQRef.current) return
    lastSetQRef.current = nextQ
    updateQuery({ q: nextQ || null, page: null }, { replace: true })
  }, [debouncedSearch, updateQuery])

  const query = useQuery({
    queryKey: ['cases', { q: urlQ, status, page, sort: sortParam }],
    queryFn: () =>
      listCases({
        q: urlQ || undefined,
        status: status || undefined,
        page,
        size: PAGE_SIZE,
        sort: sortParam || undefined,
      }),
    placeholderData: keepPreviousData,
  })

  const hasFilters = Boolean(urlQ || status)
  const data = query.data

  function handleStatusChange(event) {
    updateQuery({ status: event.target.value || null, page: null })
  }

  function handleSortChange(field, direction) {
    updateQuery({ sort: `${field},${direction}`, page: null })
  }

  function handlePageChange(nextPage) {
    updateQuery({ page: nextPage > 0 ? nextPage : null })
  }

  function clearFilters() {
    lastSetQRef.current = ''
    setSearchInput('')
    updateQuery({ q: null, status: null, page: null })
  }

  const emptyAction = hasFilters ? (
    <Button variant="secondary" onClick={clearFilters}>
      Clear filters
    </Button>
  ) : canCreateCase ? (
    <Link to="/cases/new" className={buttonClassName({ variant: 'secondary' })}>
      New case
    </Link>
  ) : undefined

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title="Cases"
        subtitle="Case files you can access, with status and classification."
        actions={
          canCreateCase ? (
            <Link to="/cases/new" className={buttonClassName()}>
              <Plus className="size-4" aria-hidden="true" />
              New case
            </Link>
          ) : null
        }
      />

      <div className="flex flex-col gap-3 md:flex-row md:items-end">
        <Input
          label="Search cases"
          type="search"
          placeholder="Case number, title or description"
          value={searchInput}
          onChange={(event) => setSearchInput(event.target.value)}
          wrapperClassName="min-w-0 flex-1"
        />
        <Select
          label="Status"
          value={status}
          onChange={handleStatusChange}
          wrapperClassName="md:w-60"
        >
          <option value="">All statuses</option>
          {Object.entries(CASE_STATUS_LABELS).map(([value, label]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </Select>
      </div>

      <Card padded={false} className="p-4 sm:p-5">
        <DataTable
          columns={CASE_COLUMNS}
          rows={data?.content ?? []}
          getRowKey={(row) => row.id}
          isLoading={query.isLoading}
          skeletonRows={5}
          error={query.isError ? query.error : null}
          onRetry={() => query.refetch()}
          sort={sort}
          onSortChange={handleSortChange}
          caption="Cases"
          emptyTitle={hasFilters ? 'No cases match your filters' : 'No cases yet'}
          emptyMessage={
            hasFilters
              ? 'Try a different search term or status.'
              : canCreateCase
                ? 'Create a case to start adding documents and team members.'
                : 'Cases you are assigned to will appear here.'
          }
          emptyAction={emptyAction}
        />
      </Card>

      {!query.isError && data?.totalElements > 0 ? (
        <Pagination
          page={data.page ?? page}
          totalPages={data.totalPages ?? 0}
          totalElements={data.totalElements ?? 0}
          pageSize={data.size ?? PAGE_SIZE}
          onPageChange={handlePageChange}
        />
      ) : null}
    </div>
  )
}
