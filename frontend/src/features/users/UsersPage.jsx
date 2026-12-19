import { useState } from 'react'
import { useQuery, useMutation } from '@tanstack/react-query'
import { User, ShieldCheck, Plus } from 'lucide-react'
import { listUsers, inviteUser, patchUser } from '../../api/users.js'
import { PageHeader } from '../../components/PageHeader.jsx'
import { Card } from '../../components/Card.jsx'
import { Button } from '../../components/Button.jsx'
import { Input } from '../../components/Input.jsx'
import { Select } from '../../components/Select.jsx'
import { EmptyState } from '../../components/EmptyState.jsx'

const ROLES = [
  { value: 'ADMIN', label: 'Admin', desc: 'Full system access' },
  { value: 'INVESTIGATING_OFFICER', label: 'Investigating Officer', desc: 'Creates and manages cases' },
  { value: 'PROSECUTOR', label: 'Prosecutor', desc: 'Approves and reviews documents' },
  { value: 'COURT_CLERK', label: 'Court Clerk', desc: 'Manages case filings' },
  { value: 'FORENSIC_ANALYST', label: 'Forensic Analyst', desc: 'Analyzes evidence' },
  { value: 'AUDITOR', label: 'Auditor', desc: 'Read-only audit access' },
]

const STATUSES = ['ACTIVE', 'DISABLED', 'INVITED']

export default function UsersPage() {
  const [inviteOpen, setInviteOpen] = useState(false)
  const [formData, setFormData] = useState({ email: '', fullName: '', role: 'INVESTIGATING_OFFICER', departmentId: '', badgeId: '' })

  const { data: users, isLoading, refetch } = useQuery({
    queryKey: ['users'],
    queryFn: () => listUsers().then((r) => r.content ?? []),
  })

  const inviteMutation = useMutation({
    mutationFn: () => inviteUser(formData),
    onSuccess: () => {
      setInviteOpen(false)
      setFormData({ email: '', fullName: '', role: 'INVESTIGATING_OFFICER', departmentId: '', badgeId: '' })
      refetch()
    },
  })

  const patchMutation = useMutation({
    mutationFn: ({ id, role, status }) => patchUser(id, { role, status }),
    onSuccess: () => refetch(),
  })

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <div className="h-8 w-24 rounded-full bg-surface-hover animate-pulse" />
          <p className="text-small text-text-muted">Loading users…</p>
        </div>
      </div>
    )
  }

  return (
    <div className="flex min-h-screen flex-col">
      <PageHeader title="Users and roles" subtitle="Manage user accounts, roles and access." />

      <div className="mx-auto w-full max-w-6xl px-4 py-6 md:px-10 md:py-8">
        <div className="flex items-center justify-between mb-6">
          <Button onClick={() => setInviteOpen(true)}>
            <Plus className="size-4 mr-2" aria-hidden="true" />
            Invite user
          </Button>
        </div>

        <div className="grid gap-6 lg:grid-cols-12">
          <div className="lg:col-span-8">
            <Card title="Users">
              {users && users.length === 0 ? (
                <EmptyState icon={User} title="No users" description="Invite a user to get started." />
              ) : (
                <div className="divide-y divide-divider">
                  {users.map((u) => (
                    <div key={u.id} className="p-4 hover:bg-surface-hover transition-colors">
                      <div className="flex items-start justify-between gap-3">
                        <div className="flex-1">
                          <div className="flex items-center gap-3">
                            <div className="shrink-0 p-1.5 rounded-full bg-surface-nav">
                              <User className="size-5" aria-hidden="true" />
                            </div>
                            <div>
                              <p className="text-body text-text font-medium">{u.fullName}</p>
                              <p className="text-small text-text-muted">{u.email}</p>
                            </div>
                          </div>
                          <p className="mt-2 text-small text-text-muted">{u.departmentName ?? 'No department'}</p>
                        </div>
                        <div className="flex items-center gap-2">
                          <Select
                            value={u.role}
                            onChange={(e) => patchMutation.mutate({ id: u.id, role: e.target.value, status: u.status })}
                            className="w-40"
                          >
                            {ROLES.map((r) => (
                              <option key={r.value} value={r.value}>
                                {r.label}
                              </option>
                            ))}
                          </Select>
                          <Select
                            value={u.status}
                            onChange={(e) => patchMutation.mutate({ id: u.id, role: u.role, status: e.target.value })}
                            className="w-40"
                          >
                            {STATUSES.map((s) => (
                              <option key={s} value={s}>
                                {s}
                              </option>
                            ))}
                          </Select>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </Card>
          </div>

          <div className="lg:col-span-4">
            <Card title="Roles">
              <p className="text-small text-text-muted mb-4">Assign one of six roles to each user. Server enforces all access.</p>
              <div className="space-y-3">
                {ROLES.map((r) => (
                  <div key={r.value} className="p-3 rounded-control border border-border-input bg-surface-nav">
                    <div className="flex items-center gap-2 mb-1">
                      <ShieldCheck className="size-4 text-cyan shrink-0" aria-hidden="true" />
                      <span className="text-body text-text font-medium">{r.label}</span>
                    </div>
                    <p className="text-small text-text-muted">{r.desc}</p>
                  </div>
                ))}
              </div>
            </Card>
          </div>
        </div>
      </div>

      {inviteOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
          <Card className="w-full max-w-md">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-body text-text font-semibold">Invite user</h2>
              <Button variant="secondary" size="sm" onClick={() => setInviteOpen(false)}>
                Cancel
              </Button>
            </div>
            <div className="space-y-4">
              <Input
                label="Email"
                value={formData.email}
                onChange={(e) => setFormData((p) => ({ ...p, email: e.target.value }))}
                placeholder="name@example.org"
              />
              <Input
                label="Full name"
                value={formData.fullName}
                onChange={(e) => setFormData((p) => ({ ...p, fullName: e.target.value }))}
                placeholder="Asha Rao"
              />
              <Select
                label="Role"
                value={formData.role}
                onChange={(e) => setFormData((p) => ({ ...p, role: e.target.value }))}
              >
                {ROLES.map((r) => (
                  <option key={r.value} value={r.value}>
                    {r.label}
                  </option>
                ))}
              </Select>
              <Input
                label="Badge ID (optional)"
                value={formData.badgeId}
                onChange={(e) => setFormData((p) => ({ ...p, badgeId: e.target.value }))}
                placeholder="BR-0001"
              />
            </div>
            <div className="flex gap-3 mt-6">
              <Button variant="secondary" size="sm" onClick={() => setInviteOpen(false)}>
                Cancel
              </Button>
              <Button
                onClick={() => inviteMutation.mutate()}
                disabled={inviteMutation.isPending || !formData.email || !formData.fullName}
                className="flex-1"
              >
                {inviteMutation.isPending ? 'Inviting…' : 'Invite'}
              </Button>
            </div>
          </Card>
        </div>
      )}
    </div>
  )
}
