import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { DataTable } from '../../components/DataTable.jsx'
import { EmptyState } from '../../components/EmptyState.jsx'
import { Input } from '../../components/Input.jsx'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Skeleton } from '../../components/Skeleton.jsx'
import { StatCard } from '../../components/StatCard.jsx'
import { Tag } from '../../components/Tag.jsx'
import { getDashboard } from '../../api/dashboard.js'
import { describeActivity, formatIntegrityStatus } from '../../lib/activity.js'
import { DOCUMENT_TYPE_LABELS } from '../../lib/constants.js'
import { formatCount, formatDateTime } from '../../lib/formatters.js'

const RECENT_DOCUMENT_COLUMNS = [
  {
    key: 'title',
    header: 'Title',
    render: (row) => (
      <Link
        to={`/documents/${row.id}`}
        className="font-semibold text-text hover:text-cyan hover:underline"
      >
        {row.title}
      </Link>
    ),
  },
  {
    key: 'docType',
    header: 'Type',
    render: (row) => DOCUMENT_TYPE_LABELS[row.docType] ?? row.docType ?? '—',
  },
  {
    key: 'classification',
    header: 'Classification',
    render: (row) => <Tag classification={row.classification} />,
  },
]

function ActivitySkeleton() {
  return (
    <div className="flex flex-col gap-4" aria-hidden="true">
      {Array.from({ length: 4 }, (_, index) => (
        <div key={index}>
          <Skeleton className="h-4 w-full max-w-56" />
          <Skeleton className="mt-1.5 h-3 w-28" />
        </div>
      ))}
    </div>
  )
}

export default function DashboardPage() {
  const navigate = useNavigate()
  const [searchText, setSearchText] = useState('')
  const query = useQuery({ queryKey: ['dashboard'], queryFn: getDashboard })
  const data = query.data

  function handleSearch(event) {
    event.preventDefault()
    const term = searchText.trim()
    navigate(term ? `/search?q=${encodeURIComponent(term)}` : '/search')
  }

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title="Dashboard"
        subtitle="Overview of your cases, documents and pending approvals."
        actions={
          <form onSubmit={handleSearch} role="search" className="w-full md:w-80">
            <Input
              label="Search"
              type="search"
              placeholder="Cases, documents, tags"
              value={searchText}
              onChange={(event) => setSearchText(event.target.value)}
              wrapperClassName="min-w-0"
            />
          </form>
        }
      />

      {query.isError ? (
        <Alert tone="error" title="Unable to load the dashboard">
          <p>{query.error?.message || 'Something went wrong while loading the dashboard.'}</p>
          <Button
            variant="secondary"
            size="sm"
            className="mt-3"
            onClick={() => query.refetch()}
            loading={query.isFetching}
          >
            Try again
          </Button>
        </Alert>
      ) : (
        <>
          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatCard label="Active cases" value={formatCount(data?.activeCases)} isLoading={query.isLoading} />
            <StatCard label="Documents" value={formatCount(data?.documents)} isLoading={query.isLoading} />
            <StatCard
              label="Pending approvals"
              value={formatCount(data?.pendingApprovals)}
              isLoading={query.isLoading}
            />
            <StatCard
              label="Integrity checks"
              value={formatIntegrityStatus(data?.integrityStatus)}
              isLoading={query.isLoading}
            />
          </div>

          <div className="grid grid-cols-1 gap-4 lg:grid-cols-3 lg:items-start">
            <Card title="Recent documents" className="lg:col-span-2">
              <DataTable
                columns={RECENT_DOCUMENT_COLUMNS}
                rows={data?.recentDocuments ?? []}
                getRowKey={(row) => row.id}
                isLoading={query.isLoading}
                skeletonRows={4}
                caption="Recent documents"
                emptyTitle="No recent documents"
                emptyMessage="Documents uploaded to your cases will appear here."
              />
            </Card>

            <Card title="Recent activity">
              {query.isLoading ? (
                <ActivitySkeleton />
              ) : (data?.recentActivity ?? []).length === 0 ? (
                <EmptyState
                  title="No recent activity"
                  description="Actions on your cases and documents will appear here."
                />
              ) : (
                <ul className="flex flex-col divide-y divide-divider">
                  {data.recentActivity.map((activity) => (
                    <li key={activity.id} className="py-3 first:pt-0 last:pb-0">
                      <p className="text-body text-text">{describeActivity(activity)}</p>
                      <p className="mt-0.5 text-small text-text-muted">{formatDateTime(activity.occurredAt)}</p>
                    </li>
                  ))}
                </ul>
              )}
            </Card>
          </div>
        </>
      )}
    </div>
  )
}
