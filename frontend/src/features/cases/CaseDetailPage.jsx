import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { ArrowLeft, FolderKanban } from 'lucide-react'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { DataTable } from '../../components/DataTable.jsx'
import { EmptyState } from '../../components/EmptyState.jsx'
import { HashText } from '../../components/HashText.jsx'
import { Pagination } from '../../components/Pagination.jsx'
import { Skeleton } from '../../components/Skeleton.jsx'
import { StatusPill } from '../../components/StatusPill.jsx'
import { getCase, listCaseDocuments } from '../../api/cases.js'
import { usePermissions } from '../../hooks/usePermissions.js'
import { CASE_STATUS_LABELS, DOCUMENT_TYPE_LABELS } from '../../lib/constants.js'
import { formatClassification } from '../../lib/formatters.js'
import { buttonClassName } from '../../lib/ui.js'
import { CaseTeamCard } from './CaseTeamCard.jsx'
import { ChainOfCustodyCard } from './ChainOfCustodyCard.jsx'

const DOC_PAGE_SIZE = 10
const DOC_SORT_FIELDS = new Set(['title', 'docType', 'approvalStatus'])

function parseDocSort(sortParam) {
  if (!sortParam) return null
  const [field, rawDirection] = sortParam.split(',')
  if (!field || !DOC_SORT_FIELDS.has(field)) return null
  return { field, direction: rawDirection === 'asc' ? 'asc' : 'desc' }
}

function DocumentStatusPill({ approvalStatus }) {
  if (approvalStatus === 'PENDING') {
    return <StatusPill status="PENDING" label="Pending approval" tone="warn" />
  }
  return <StatusPill status={approvalStatus} />
}

const DOCUMENT_COLUMNS = [
  {
    key: 'title',
    header: 'Title',
    sortable: true,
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
    sortable: true,
    render: (row) => DOCUMENT_TYPE_LABELS[row.docType] ?? row.docType ?? '—',
  },
  {
    key: 'version',
    header: 'Version',
    render: (row) => (row.currentVersionNo != null ? `v${row.currentVersionNo}` : '—'),
  },
  {
    key: 'sha256',
    header: 'SHA-256',
    render: (row) => <HashText hash={row.sha256} />,
  },
  {
    key: 'approvalStatus',
    header: 'Status',
    sortable: true,
    render: (row) => <DocumentStatusPill approvalStatus={row.approvalStatus} />,
  },
]

function BackToCasesLink() {
  return (
    <Link
      to="/cases"
      className="inline-flex w-fit items-center gap-1.5 text-body font-semibold text-cyan underline underline-offset-2 hover:text-cyan-hover"
    >
      <ArrowLeft className="size-4" aria-hidden="true" />
      Back to cases
    </Link>
  )
}

function CaseDetailSkeleton() {
  return (
    <div className="flex flex-col gap-4" role="status" aria-live="polite">
      <span className="sr-only">Loading case…</span>
      <div className="flex flex-col gap-2">
        <Skeleton className="h-4 w-28" />
        <Skeleton className="mt-1 h-7 w-56 max-w-full" />
        <Skeleton className="h-4 w-80 max-w-full" />
      </div>
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3 lg:items-start">
        <Card className="lg:col-span-2">
          <div className="flex items-center justify-between gap-3">
            <Skeleton className="h-5 w-28" />
            <Skeleton className="h-11 w-40" />
          </div>
          <div className="mt-6 flex flex-col gap-4">
            {[0, 1, 2, 3].map((item) => (
              <Skeleton key={item} className="h-5 w-full" />
            ))}
          </div>
        </Card>
        <div className="flex flex-col gap-4">
          <Card>
            <Skeleton className="h-5 w-24" />
            <div className="mt-4 flex flex-col gap-4">
              {[0, 1, 2].map((item) => (
                <div key={item}>
                  <Skeleton className="h-4 w-32 max-w-full" />
                  <Skeleton className="mt-1.5 h-3 w-20" />
                </div>
              ))}
            </div>
          </Card>
          <Card>
            <Skeleton className="h-5 w-36" />
            <Skeleton className="mt-3 h-4 w-full" />
            <Skeleton className="mt-2 h-4 w-2/3" />
            <Skeleton className="mt-4 h-11 w-32" />
          </Card>
        </div>
      </div>
    </div>
  )
}

export default function CaseDetailPage() {
  const { id } = useParams()
  const [docView, setDocView] = useState({ caseId: id, page: 0, sort: null })
  const docPage = docView.caseId === id ? docView.page : 0
  const docSort = docView.caseId === id ? docView.sort : null

  const caseQuery = useQuery({
    queryKey: ['cases', id],
    queryFn: () => getCase(id),
    enabled: Boolean(id),
  })
  const caseData = caseQuery.data

  const docsQuery = useQuery({
    queryKey: ['cases', id, 'documents', { page: docPage, sort: docSort }],
    queryFn: () =>
      listCaseDocuments(id, {
        page: docPage,
        size: DOC_PAGE_SIZE,
        sort: docSort || undefined,
      }),
    enabled: Boolean(caseData),
    placeholderData: keepPreviousData,
  })

  const { canUpload, canManageMembers } = usePermissions(caseData?.accessLevel ?? null)

  if (!id || (caseQuery.isError && caseQuery.error?.status === 403)) {
    return null
  }

  if (caseQuery.isLoading) {
    return <CaseDetailSkeleton />
  }

  if (caseQuery.isError) {
    if (caseQuery.error?.status === 404) {
      return (
        <div className="flex flex-col gap-4">
          <BackToCasesLink />
          <Card>
            <EmptyState
              icon={FolderKanban}
              title="Case not found"
              description="This case may have been removed or the link is incorrect."
              action={
                <Link to="/cases" className={buttonClassName({ variant: 'secondary' })}>
                  Back to cases
                </Link>
              }
            />
          </Card>
        </div>
      )
    }
    return (
      <div className="flex flex-col gap-4">
        <BackToCasesLink />
        <Alert tone="error" title="Unable to load this case">
          <p>{caseQuery.error?.message || 'Something went wrong while loading this case.'}</p>
          <Button
            variant="secondary"
            size="sm"
            className="mt-3"
            onClick={() => caseQuery.refetch()}
            loading={caseQuery.isFetching}
          >
            Try again
          </Button>
        </Alert>
      </div>
    )
  }

  if (!caseData) return null

  const docSortState = parseDocSort(docSort)

  function handleDocSortChange(field, direction) {
    setDocView({ caseId: id, page: 0, sort: `${field},${direction}` })
  }

  function handleDocPageChange(nextPage) {
    setDocView({ caseId: id, page: nextPage, sort: docSort })
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-1">
        <BackToCasesLink />
        <h1 className="mt-1 text-page-title-mobile font-bold text-text md:text-page-title">
          Case {caseData.caseNumber}
        </h1>
        <p className="text-body text-text-muted">
          Investigating officer: {caseData.leadOfficer?.fullName ?? '—'} · Status:{' '}
          {CASE_STATUS_LABELS[caseData.status] ?? caseData.status ?? '—'} · Classification:{' '}
          {formatClassification(caseData.classification)}
        </p>
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3 lg:items-start">
        <Card
          title="Documents"
          className="lg:col-span-2"
          actions={
            canUpload ? (
              <Link
                to={`/documents/upload?caseId=${encodeURIComponent(caseData.id)}`}
                className={buttonClassName()}
              >
                Upload document
              </Link>
            ) : null
          }
        >
          <DataTable
            columns={DOCUMENT_COLUMNS}
            rows={docsQuery.data?.content ?? []}
            getRowKey={(row) => row.id}
            isLoading={docsQuery.isLoading}
            skeletonRows={4}
            error={docsQuery.isError ? docsQuery.error : null}
            onRetry={() => docsQuery.refetch()}
            sort={docSortState}
            onSortChange={handleDocSortChange}
            caption="Case documents"
            emptyTitle="No documents in this case"
            emptyMessage={
              canUpload
                ? 'Upload the first document to start the case record.'
                : 'Documents will appear here once they are added.'
            }
          />
          {!docsQuery.isError && (docsQuery.data?.totalElements ?? 0) > 0 ? (
            <Pagination
              className="mt-4"
              page={docsQuery.data?.page ?? docPage}
              totalPages={docsQuery.data?.totalPages ?? 0}
              totalElements={docsQuery.data?.totalElements ?? 0}
              pageSize={docsQuery.data?.size ?? DOC_PAGE_SIZE}
              onPageChange={handleDocPageChange}
            />
          ) : null}
        </Card>

        <div className="flex flex-col gap-4">
          <CaseTeamCard caseData={caseData} canManage={canManageMembers} />
          <ChainOfCustodyCard caseData={caseData} />
        </div>
      </div>
    </div>
  )
}
