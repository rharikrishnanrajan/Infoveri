import { useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { ChevronDown, UserMinus, UserPlus } from 'lucide-react'
import { Alert } from '../../components/Alert.jsx'
import { Button } from '../../components/Button.jsx'
import { Card } from '../../components/Card.jsx'
import { ConfirmDialog } from '../../components/ConfirmDialog.jsx'
import { Modal } from '../../components/Modal.jsx'
import { Select } from '../../components/Select.jsx'
import { Skeleton } from '../../components/Skeleton.jsx'
import { listCaseMembers, removeCaseMember, upsertCaseMember } from '../../api/cases.js'
import { lookupUsers } from '../../api/users.js'
import { useToast } from '../../hooks/useToast.js'
import {
  ACCESS_LEVELS,
  ACCESS_LEVEL_LABELS,
} from '../../lib/constants.js'
import { formatRole } from '../../lib/formatters.js'

const ACCESS_OPTIONS = Object.values(ACCESS_LEVELS)

function MembersSkeleton() {
  return (
    <div className="flex flex-col gap-4" aria-hidden="true">
      {[0, 1, 2].map((item) => (
        <div key={item}>
          <Skeleton className="h-4 w-32 max-w-full" />
          <Skeleton className="mt-1.5 h-3 w-20" />
        </div>
      ))}
    </div>
  )
}

export function CaseTeamCard({ caseData, canManage }) {
  const queryClient = useQueryClient()
  const { toast } = useToast()
  const [addOpen, setAddOpen] = useState(false)
  const [selectedUserId, setSelectedUserId] = useState('')
  const [selectedAccess, setSelectedAccess] = useState('VIEW')
  const [addError, setAddError] = useState(null)
  const [adding, setAdding] = useState(false)
  const [updatingUserId, setUpdatingUserId] = useState(null)
  const [memberToRemove, setMemberToRemove] = useState(null)

  const membersQuery = useQuery({
    queryKey: ['cases', caseData.id, 'members'],
    queryFn: () => listCaseMembers(caseData.id),
  })

  const lookupQuery = useQuery({
    queryKey: ['users', 'lookup'],
    queryFn: () => lookupUsers(),
    enabled: addOpen,
  })

  const leadOfficer = caseData.leadOfficer ?? null
  const members = Array.isArray(membersQuery.data) ? membersQuery.data : []
  const visibleMembers = members.filter((member) => member.userId !== leadOfficer?.id)
  const takenIds = new Set([
    ...(leadOfficer?.id ? [leadOfficer.id] : []),
    ...visibleMembers.map((member) => member.userId),
  ])
  const lookupUsersList = Array.isArray(lookupQuery.data) ? lookupQuery.data : []
  const selectableUsers = lookupUsersList.filter((user) => !takenIds.has(user.id))

  async function refreshMembers() {
    await queryClient.invalidateQueries({ queryKey: ['cases', caseData.id, 'members'] })
  }

  function openAdd() {
    setSelectedUserId('')
    setSelectedAccess('VIEW')
    setAddError(null)
    setAddOpen(true)
  }

  function closeAdd() {
    if (adding) return
    setAddOpen(false)
    setAddError(null)
  }

  async function handleAdd(event) {
    event.preventDefault()
    if (!selectedUserId || adding) return
    const selectedUser = lookupUsersList.find((user) => user.id === selectedUserId)
    setAdding(true)
    setAddError(null)
    try {
      await upsertCaseMember({
        caseId: caseData.id,
        userId: selectedUserId,
        access: selectedAccess,
      })
      await refreshMembers()
      setAddOpen(false)
      toast({
        tone: 'success',
        title: 'Team member added',
        description: `${selectedUser?.fullName ?? 'User'} now has ${ACCESS_LEVEL_LABELS[selectedAccess] ?? selectedAccess} access.`,
      })
    } catch (error) {
      setAddError(error?.message || 'Unable to add the team member. Try again.')
    } finally {
      setAdding(false)
    }
  }

  async function handleAccessChange(member, event) {
    const nextAccess = event.target.value
    if (nextAccess === member.access || updatingUserId) return
    setUpdatingUserId(member.userId)
    try {
      await upsertCaseMember({ caseId: caseData.id, userId: member.userId, access: nextAccess })
      await refreshMembers()
      toast({
        tone: 'success',
        title: 'Access updated',
        description: `${member.fullName} now has ${ACCESS_LEVEL_LABELS[nextAccess] ?? nextAccess} access.`,
      })
    } catch (error) {
      event.target.value = member.access
      toast({
        tone: 'error',
        title: 'Unable to update access',
        description: error?.message || 'Try again.',
      })
    } finally {
      setUpdatingUserId(null)
    }
  }

  async function handleRemoveMember() {
    const member = memberToRemove
    if (!member) return
    try {
      await removeCaseMember({ caseId: caseData.id, userId: member.userId })
      setMemberToRemove(null)
      await refreshMembers()
      toast({
        tone: 'success',
        title: 'Team member removed',
        description: `${member.fullName} no longer has access to this case.`,
      })
    } catch (error) {
      toast({
        tone: 'error',
        title: 'Unable to remove team member',
        description: error?.message || 'Try again.',
      })
      throw error
    }
  }

  return (
    <Card title="Case team">
      {membersQuery.isLoading ? (
        <MembersSkeleton />
      ) : membersQuery.isError ? (
        <Alert tone="error">
          <p>{membersQuery.error?.message || 'Unable to load the case team.'}</p>
          <Button
            variant="secondary"
            size="sm"
            className="mt-3"
            onClick={() => membersQuery.refetch()}
            loading={membersQuery.isFetching}
          >
            Try again
          </Button>
        </Alert>
      ) : (
        <>
          <ul className="flex flex-col divide-y divide-divider">
            {leadOfficer ? (
              <li className="flex items-start justify-between gap-3 py-3 first:pt-0">
                <div className="min-w-0">
                  <p className="truncate text-body font-semibold text-text">{leadOfficer.fullName}</p>
                  <p className="text-small text-text-muted">Lead officer</p>
                </div>
                <span className="text-small font-semibold text-text-muted">
                  {ACCESS_LEVEL_LABELS.EDIT}
                </span>
              </li>
            ) : null}

            {visibleMembers.map((member) => {
              const accessId = `member-access-${member.userId}`
              const updatePending = updatingUserId === member.userId
              return (
                <li
                  key={member.userId}
                  className="flex flex-wrap items-center justify-between gap-2 py-3"
                >
                  <div className="min-w-0 flex-1 basis-36">
                    <p className="truncate text-body font-semibold text-text">{member.fullName}</p>
                    <p className="text-small text-text-muted">{formatRole(member.role)}</p>
                  </div>

                  {canManage ? (
                    <div className="flex items-center gap-1.5">
                      <label htmlFor={accessId} className="text-small text-text-muted">
                        Access
                      </label>
                      <span className="relative inline-flex items-center">
                        <select
                          id={accessId}
                          value={member.access}
                          onChange={(event) => handleAccessChange(member, event)}
                          disabled={updatePending || Boolean(updatingUserId)}
                          className="h-9 appearance-none rounded-control border border-border-input bg-surface-nav py-1 pr-8 pl-3 text-small text-text focus:outline-2 focus:outline-offset-2 focus:outline-cyan disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          {ACCESS_OPTIONS.map((level) => (
                            <option key={level} value={level}>
                              {ACCESS_LEVEL_LABELS[level] ?? level}
                            </option>
                          ))}
                        </select>
                        <ChevronDown
                          className="pointer-events-none absolute right-2.5 size-3.5 text-text-muted"
                          aria-hidden="true"
                        />
                      </span>
                      <button
                        type="button"
                        aria-label={`Remove ${member.fullName} from case`}
                        onClick={() => setMemberToRemove(member)}
                        disabled={Boolean(updatingUserId)}
                        className="inline-flex size-9 items-center justify-center rounded-nav text-text-muted hover:bg-surface-hover hover:text-danger disabled:cursor-not-allowed disabled:opacity-50"
                      >
                        <UserMinus className="size-4" aria-hidden="true" />
                      </button>
                    </div>
                  ) : (
                    <span className="text-small font-semibold text-text">
                      {ACCESS_LEVEL_LABELS[member.access] ?? member.access}
                    </span>
                  )}
                </li>
              )
            })}
          </ul>

          {visibleMembers.length === 0 ? (
            <p className="mt-2 text-small text-text-muted">No team members have been added yet.</p>
          ) : null}
        </>
      )}

      {canManage && !membersQuery.isLoading && !membersQuery.isError ? (
        <Button variant="secondary" onClick={openAdd} className="mt-4 w-full">
          <UserPlus className="size-4" aria-hidden="true" />
          Add member
        </Button>
      ) : null}

      {canManage ? (
        <>
          <Modal
            open={addOpen}
            onOpenChange={(open) => {
              if (open) setAddOpen(true)
              else closeAdd()
            }}
            title="Add team member"
            description="Add an active user to this case and choose their access level."
            footer={
              <>
                <Button
                  variant="secondary"
                  className="flex-1 sm:flex-none"
                  onClick={closeAdd}
                  disabled={adding}
                >
                  Cancel
                </Button>
                <Button
                  className="flex-1 sm:flex-none"
                  onClick={handleAdd}
                  loading={adding}
                  disabled={!selectedUserId}
                >
                  Add member
                </Button>
              </>
            }
          >
            <form
              id="add-case-member-form"
              onSubmit={handleAdd}
              noValidate
              className="flex flex-col gap-3"
            >
              {addError ? <Alert tone="error">{addError}</Alert> : null}
              <Select
                label="Person"
                value={selectedUserId}
                onChange={(event) => setSelectedUserId(event.target.value)}
                disabled={lookupQuery.isLoading || adding}
                hint={
                  lookupQuery.isLoading
                    ? 'Loading active users…'
                    : lookupQuery.isError
                      ? 'Unable to load users.'
                      : selectableUsers.length === 0
                        ? 'Every active user is already on this case.'
                        : undefined
                }
              >
                <option value="">Select a person</option>
                {selectableUsers.map((user) => (
                  <option key={user.id} value={user.id}>
                    {user.fullName} — {formatRole(user.role)}
                  </option>
                ))}
              </Select>
              {lookupQuery.isError ? (
                <Button
                  variant="secondary"
                  size="sm"
                  className="self-start"
                  onClick={() => lookupQuery.refetch()}
                  loading={lookupQuery.isFetching}
                >
                  Try again
                </Button>
              ) : null}
              <Select
                label="Access level"
                value={selectedAccess}
                onChange={(event) => setSelectedAccess(event.target.value)}
                disabled={adding}
                hint="Edit access can also change case details and manage the team."
              >
                {ACCESS_OPTIONS.map((level) => (
                  <option key={level} value={level}>
                    {ACCESS_LEVEL_LABELS[level] ?? level}
                  </option>
                ))}
              </Select>
            </form>
          </Modal>

          <ConfirmDialog
            open={Boolean(memberToRemove)}
            onOpenChange={(open) => {
              if (!open) setMemberToRemove(null)
            }}
            title="Remove team member"
            description={
              memberToRemove
                ? `Remove ${memberToRemove.fullName} from this case?`
                : 'Remove this team member?'
            }
            confirmLabel="Remove"
            tone="destructive"
            onConfirm={handleRemoveMember}
          >
            <p className="text-small text-text-muted">
              They will lose access to this case and its documents immediately.
            </p>
          </ConfirmDialog>
        </>
      ) : null}
    </Card>
  )
}
