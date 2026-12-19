import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { FileText, Plus } from 'lucide-react'
import { listRetentionPolicies } from '../../api/retention.js'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Card } from '../../components/Card.jsx'
import { Button } from '../../components/Button.jsx'
import { Tag } from '../../components/Tag.jsx'
import { EmptyState } from '../../components/EmptyState.jsx'

export default function RetentionPage() {
  const [holdReason, setHoldReason] = useState('')

  const { data: policies, isLoading } = useQuery({
    queryKey: ['retention-policies'],
    queryFn: () => listRetentionPolicies().then((r) => r.content ?? []),
  })

  const handleRelease = (_id) => {
    // Release hold
  }

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <div className="h-8 w-24 rounded-full bg-surface-hover animate-pulse" />
          <p className="text-small text-text-muted">Loading retention policies…</p>
        </div>
      </div>
    )
  }

  return (
    <div className="flex min-h-screen flex-col">
      <PageHeader title="Retention and legal hold" subtitle="Manage retention policies and documents on legal hold." />

      <div className="mx-auto w-full max-w-6xl px-4 py-6 md:px-10 md:py-8">
        <div className="grid gap-6 lg:grid-cols-12">
          <div className="lg:col-span-8">
            <Card title="Retention policies">
              <div className="flex items-center justify-between mb-4">
                <p className="text-small text-text-muted">Policies define how long documents are kept before archival or deletion.</p>
                <Button variant="secondary" size="sm" onClick={() => {}}>
                  <Plus className="size-4 mr-1" aria-hidden="true" />
                  Add policy
                </Button>
              </div>
              {policies && policies.length === 0 ? (
                <EmptyState icon={FileText} title="No retention policies" description="Create a retention policy to get started." />
              ) : (
                <div className="divide-y divide-divider">
                  {policies.map((p) => (
                    <div key={p.id} className="p-4 hover:bg-surface-hover transition-colors">
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex-1">
                          <p className="text-body text-text font-medium">{p.name}</p>
                          <p className="text-small text-text-muted">{p.appliesTo}</p>
                          <p className="text-small text-text-muted">Keep for {p.retentionPeriod}</p>
                        </div>
                        <div className="text-right">
                          <Tag classification={p.classification ?? 'PUBLIC'} />
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </Card>
          </div>

          <div className="lg:col-span-4">
            <Card title="Documents on legal hold">
              <div className="space-y-4">
                <div>
                  <p className="text-small text-text-muted">A document on hold cannot be deleted or archived.</p>
                </div>
                <div className="flex flex-col gap-3">
                  <input
                    placeholder="Document ID or title"
                    value={holdReason}
                    onChange={(e) => setHoldReason(e.target.value)}
                    className="w-full px-3 py-2 rounded-control border border-border-input bg-surface-nav text-body text-text"
                  />
                  <Button
                    variant="secondary"
                    onClick={() => {}}
                    disabled={!holdReason}
                    className="w-full"
                  >
                    Place document on hold
                  </Button>
                </div>
                <div className="border-t border-divider pt-4">
                  <p className="text-small text-text-muted">Active holds</p>
                  <div className="divide-y divide-divider mt-3">
                    <div className="py-3 flex items-center justify-between">
                      <div>
                        <p className="text-body text-text">CASE-2026-014 · Exhibit A</p>
                        <p className="text-small text-text-muted">Placed 2 days ago</p>
                      </div>
                      <Button size="sm" variant="secondary" onClick={() => handleRelease('1')}>
                        Release
                      </Button>
                    </div>
                  </div>
                </div>
              </div>
            </Card>
          </div>
        </div>
      </div>
    </div>
  )
}
