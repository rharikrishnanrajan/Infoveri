import { useState } from 'react'
import { useQuery, useMutation } from '@tanstack/react-query'
import { CheckCircle2, Clock, Loader2 } from 'lucide-react'
import { getPendingApprovals, approveApproval, rejectApproval } from '../../api/approvals.js'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Card } from '../../components/Card.jsx'
import { Button } from '../../components/Button.jsx'
import { Tag } from '../../components/Tag.jsx'
import { Textarea } from '../../components/Textarea.jsx'
import { ConfirmDialog } from '../../components/ConfirmDialog.jsx'
import { EmptyState } from '../../components/EmptyState.jsx'

export default function ApprovalsPage() {
  const [tab, setTab] = useState('pending')
  const [rejectComment, setRejectComment] = useState('')
  const [rejectId, setRejectId] = useState(null)
  const [rejectOpen, setRejectOpen] = useState(false)

  const { data: approvals, isLoading, refetch } = useQuery({
    queryKey: ['approvals', tab],
    queryFn: () =>
      getPendingApprovals().then((r) => {
        const all = r.content ?? []
        if (tab === 'pending') return all.filter((a) => a.status === 'PENDING')
        if (tab === 'approved') return all.filter((a) => a.status === 'APPROVED')
        return all.filter((a) => a.status === 'REJECTED')
      }),
  })

  const approveMutation = useMutation({
    mutationFn: ({ id, comment }) => approveApproval(id, { comment }),
    onSuccess: () => {
      refetch()
    },
  })

  const rejectMutation = useMutation({
    mutationFn: ({ id, comment }) => rejectApproval(id, { comment }),
    onSuccess: () => {
      setRejectOpen(false)
      setRejectId(null)
      setRejectComment('')
      refetch()
    },
  })

  const handleApprove = (id) => {
    approveMutation.mutate({ id, comment: '' })
  }

  const handleReject = (id) => {
    setRejectId(id)
    setRejectOpen(true)
  }

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <Loader2 className="size-8 text-cyan animate-spin" />
          <p className="text-small text-text-muted">Loading approvals…</p>
        </div>
      </div>
    )
  }

  const tabs = [
    { key: 'pending', label: 'Pending', count: approvals?.filter((a) => a.status === 'PENDING').length ?? 0 },
    { key: 'approved', label: 'Approved', count: approvals?.filter((a) => a.status === 'APPROVED').length ?? 0 },
    { key: 'rejected', label: 'Rejected', count: approvals?.filter((a) => a.status === 'REJECTED').length ?? 0 },
  ]

  const activeItems = approvals?.filter((a) => a.status === tab.toUpperCase()) ?? []

  return (
    <div className="flex min-h-screen flex-col">
      <PageHeader title="Approvals" subtitle="Review and decide on document approval requests." />

      <div className="mx-auto w-full max-w-6xl px-4 py-6 md:px-10 md:py-8">
        <div className="flex flex-wrap gap-2 mb-6">
          {tabs.map((t) => (
            <Button
              key={t.key}
              variant={tab === t.key ? 'primary' : 'secondary'}
              onClick={() => setTab(t.key)}
              className="flex-1 sm:flex-none"
            >
              {t.label} ({t.count})
            </Button>
          ))}
        </div>

        <div className="grid gap-6 lg:grid-cols-12">
          <div className="lg:col-span-8">
            <Card title="Review queue">
              {activeItems.length === 0 ? (
                <EmptyState
                  icon={tab === 'pending' ? Clock : CheckCircle2}
                  title={tab === 'pending' ? 'No pending approvals' : 'No items'}
                  description={
                    tab === 'pending'
                      ? 'There are no documents awaiting your review.'
                      : `No ${tab} approvals found.`
                  }
                />
              ) : (
                <div className="divide-y divide-divider">
                  {activeItems.map((a) => (
                    <div key={a.id} className="p-4 hover:bg-surface-hover transition-colors">
                      <div className="flex items-start justify-between gap-3 mb-2">
                        <div className="flex-1">
                          <p className="text-body text-text font-medium">{a.documentTitle}</p>
                          <p className="text-small text-text-muted">{a.caseTitle} · requested by {a.requestedBy}</p>
                          <Tag classification={a.classification ?? 'PUBLIC'} />
                        </div>
                        <div className="text-right">
                          <p className="text-small text-text-muted">
                            {new Date(a.requestedAt).toLocaleString()}
                          </p>
                        </div>
                      </div>
                      {tab === 'pending' && (
                        <div className="flex items-center gap-2">
                          <Button
                            variant="secondary"
                            size="sm"
                            onClick={() => handleApprove(a.id)}
                            disabled={approveMutation.isPending}
                          >
                            {approveMutation.isPending ? <Loader2 className="size-4 animate-spin" /> : 'Approve'}
                          </Button>
                          <Button
                            variant="destructive"
                            size="sm"
                            onClick={() => handleReject(a.id)}
                            disabled={rejectMutation.isPending}
                          >
                            {rejectMutation.isPending ? <Loader2 className="size-4 animate-spin" /> : 'Reject'}
                          </Button>
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              )}
            </Card>
          </div>

          <div className="lg:col-span-4">
            {tab === 'pending' && (
              <Card title="Review comment">
                <Textarea
                  label="Comment"
                  value={rejectComment}
                  onChange={(e) => setRejectComment(e.target.value)}
                  placeholder="Required when rejecting…"
                  rows={4}
                />
                <Button
                  variant="secondary"
                  onClick={() => {
                    if (rejectId) {
                      rejectMutation.mutate({ id: rejectId, comment: rejectComment })
                    }
                  }}
                  disabled={!rejectComment || rejectMutation.isPending}
                  className="w-full"
                >
                  Submit decision
                </Button>
              </Card>
            )}
          </div>
        </div>

        <ConfirmDialog
          open={rejectOpen}
          onOpenChange={setRejectOpen}
          title="Reject approval?"
          description="A comment is required when rejecting. This decision is recorded in the audit log."
          confirmLabel="Reject"
          tone="destructive"
          onConfirm={() => {
            if (rejectId) {
              rejectMutation.mutate({ id: rejectId, comment: rejectComment })
            }
          }}
        >
          <p className="text-small text-text-muted">Explain why the document is not approved.</p>
        </ConfirmDialog>
      </div>
    </div>
  )
}
