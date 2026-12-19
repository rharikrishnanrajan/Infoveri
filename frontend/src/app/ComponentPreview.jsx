import { useState } from 'react'
import { FileCheck2 } from 'lucide-react'
import { Button } from '../components/Button.jsx'
import { Card } from '../components/Card.jsx'
import { Checkbox } from '../components/Checkbox.jsx'
import { ConfirmDialog } from '../components/ConfirmDialog.jsx'
import { DataTable } from '../components/DataTable.jsx'
import { EmptyState } from '../components/EmptyState.jsx'
import { FileDropzone } from '../components/FileDropzone.jsx'
import { HashText } from '../components/HashText.jsx'
import { Input } from '../components/Input.jsx'
import { Logo } from '../components/Logo.jsx'
import { Modal } from '../components/Modal.jsx'
import { PageHeader } from '../components/PageHeader.jsx'
import { Select } from '../components/Select.jsx'
import { Skeleton } from '../components/Skeleton.jsx'
import { StatusPill } from '../components/StatusPill.jsx'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '../components/Tabs.jsx'
import { Tag } from '../components/Tag.jsx'
import { Textarea } from '../components/Textarea.jsx'
import { useToast } from '../hooks/useToast.js'

const SAMPLE_HASH = '9c41b7e2d8f03a65c14e7b2d90a6f3c8e51b7d2a4f6c8e0b1d3f5a7c9e2b4d6f'

const SAMPLE_ROWS = [
  {
    id: '1',
    title: 'Forensic lab report',
    caseNumber: 'CASE-2026-014',
    classification: 'CONFIDENTIAL',
    status: 'PENDING_APPROVAL',
    hash: SAMPLE_HASH,
  },
  {
    id: '2',
    title: 'Witness statement',
    caseNumber: 'CASE-2026-009',
    classification: 'SECRET',
    status: 'VERIFIED',
    hash: '1f0a9c8b7d6e5f4a3b2c1d0e9f8a7b6c5d4e3f2a1b0c9d8e7f6a5b4c3d2e1f0a',
  },
  {
    id: '3',
    title: 'Public notice summary',
    caseNumber: 'CASE-2026-003',
    classification: 'PUBLIC',
    status: 'ACTIVE',
    hash: '7b2d4f6a8c0e1f3a5b7d9f1e3a5c7b9d1f3a5c7e9b1d3f5a7c9e1b3d5f7a9c1e',
  },
]

const SAMPLE_COLUMNS = [
  {
    key: 'title',
    header: 'Title',
    render: (row) => <span className="font-semibold text-cyan">{row.title}</span>,
  },
  { key: 'caseNumber', header: 'Case' },
  {
    key: 'classification',
    header: 'Classification',
    render: (row) => <Tag classification={row.classification} />,
  },
  {
    key: 'status',
    header: 'Status',
    render: (row) => <StatusPill status={row.status} />,
  },
  {
    key: 'hash',
    header: 'SHA-256',
    render: (row) => <HashText hash={row.hash} />,
  },
]

export default function ComponentPreview() {
  const { toast } = useToast()
  const [file, setFile] = useState(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [tableLoading, setTableLoading] = useState(false)

  async function handleConfirm() {
    await new Promise((resolve) => setTimeout(resolve, 400))
    setConfirmOpen(false)
    toast({ tone: 'success', title: 'Action confirmed', description: 'The confirmation dialog closed.' })
  }

  return (
    <main className="mx-auto flex min-h-screen w-full max-w-6xl flex-col gap-4 px-4 py-6 md:px-10 md:pt-5 md:pb-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Logo />
        <span className="rounded-full border border-border px-3 py-1 text-tag font-semibold tracking-wide text-text-muted uppercase">
          Dev only · /dev/components
        </span>
      </div>

      <PageHeader
        title="Shared components"
        subtitle="Preview of the Infoveri design-system components and their states."
        actions={
          <Button
            variant="secondary"
            onClick={() =>
              toast({ tone: 'info', title: 'Preview toast', description: 'Toasts appear above the mobile navigation.' })
            }
          >
            Show toast
          </Button>
        }
      />

      <Card title="Logo" description="Uses src/assets/logo.png when present; placeholder shield otherwise.">
        <div className="flex flex-wrap items-end gap-6">
          <div className="flex flex-col items-center gap-2">
            <Logo size="sm" showWordmark={false} />
            <span className="text-tag text-text-muted">sm</span>
          </div>
          <div className="flex flex-col items-center gap-2">
            <Logo size="md" showWordmark={false} />
            <span className="text-tag text-text-muted">md</span>
          </div>
          <div className="flex flex-col items-center gap-2">
            <Logo size="lg" showWordmark={false} />
            <span className="text-tag text-text-muted">lg</span>
          </div>
          <Logo size="md" />
        </div>
      </Card>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <Card title="Buttons" description="Primary, secondary, destructive, small, loading and disabled.">
          <div className="flex flex-wrap items-center gap-2">
            <Button>Primary</Button>
            <Button variant="secondary">Secondary</Button>
            <Button variant="destructive">Reject</Button>
            <Button size="sm" variant="secondary">
              Small
            </Button>
            <Button loading>Loading</Button>
            <Button disabled>Disabled</Button>
          </div>
        </Card>

        <Card title="Tags and status pills" description="Every label carries text; color is never the only signal.">
          <div className="flex flex-col gap-4">
            <div className="flex flex-wrap gap-2">
              <Tag classification="SECRET" />
              <Tag classification="CONFIDENTIAL" />
              <Tag classification="PUBLIC" />
            </div>
            <div className="flex flex-wrap gap-2">
              <StatusPill status="VERIFIED" />
              <StatusPill status="SIGNED" />
              <StatusPill status="PENDING_APPROVAL" />
              <StatusPill status="ACTIVE" />
              <StatusPill status="EXPIRING_SOON" />
              <StatusPill status="APPROVED" />
              <StatusPill status="REJECTED" />
            </div>
            <HashText hash={SAMPLE_HASH} />
          </div>
        </Card>
      </div>

      <Card title="Form fields" description="Visible labels, inline errors and hints.">
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
          <Input label="Email or badge ID" placeholder="name@example.org" autoComplete="username" />
          <Input
            label="Title"
            defaultValue="Exhibit list"
            hint="Shown in lists and search results."
            error="Title is required"
          />
          <Select label="Classification" defaultValue="CONFIDENTIAL">
            <option value="PUBLIC">Public</option>
            <option value="CONFIDENTIAL">Confidential</option>
            <option value="SECRET">Secret</option>
          </Select>
          <Textarea label="Description" placeholder="Short case description" rows={3} hint="Optional" />
          <Checkbox label="I have read and agree to the Terms and Conditions" defaultChecked />
          <div className="md:col-span-2">
            <FileDropzone file={file} onFileChange={setFile} />
          </div>
        </div>
      </Card>

      <Card title="Tabs">
        <Tabs defaultValue="overview">
          <TabsList aria-label="Preview tabs">
            <TabsTrigger value="overview">Overview</TabsTrigger>
            <TabsTrigger value="details">Details</TabsTrigger>
          </TabsList>
          <TabsContent value="overview">Overview panel content.</TabsContent>
          <TabsContent value="details">Details panel content.</TabsContent>
        </Tabs>
      </Card>

      <Card
        title="Data table"
        description="Desktop header row; on mobile each row becomes label and value pairs."
        actions={
          <Button size="sm" variant="secondary" onClick={() => setTableLoading((value) => !value)}>
            {tableLoading ? 'Show rows' : 'Show loading'}
          </Button>
        }
      >
        <DataTable
          columns={SAMPLE_COLUMNS}
          rows={SAMPLE_ROWS}
          getRowKey={(row) => row.id}
          isLoading={tableLoading}
          caption="Sample documents"
          emptyTitle="No documents yet"
          emptyMessage="Uploaded documents for this case will appear here."
        />
      </Card>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <Card title="Empty state and skeleton">
          <div className="flex flex-col gap-4">
            <EmptyState
              icon={FileCheck2}
              title="No approvals waiting"
              description="Requests for your review will appear here."
              action={
                <Button size="sm" variant="secondary">
                  Refresh
                </Button>
              }
            />
            <div className="flex flex-col gap-2" aria-hidden="true">
              <Skeleton className="h-4 w-2/3" />
              <Skeleton className="h-4 w-1/2" />
              <Skeleton className="h-4 w-3/4" />
            </div>
          </div>
        </Card>

        <Card title="Dialogs and toasts">
          <div className="flex flex-wrap gap-2">
            <Button variant="secondary" onClick={() => setModalOpen(true)}>
              Open modal
            </Button>
            <Button variant="destructive" onClick={() => setConfirmOpen(true)}>
              Open confirm dialog
            </Button>
            <Button
              variant="secondary"
              onClick={() => toast({ tone: 'error', title: 'Upload failed', description: 'File too large.' })}
            >
              Error toast
            </Button>
          </div>
        </Card>
      </div>

      <Modal
        open={modalOpen}
        onOpenChange={setModalOpen}
        title="Modal title"
        description="Focus is trapped inside and Escape closes the dialog."
        footer={
          <Button className="flex-1 sm:flex-none" onClick={() => setModalOpen(false)}>
            Close
          </Button>
        }
      >
        <p>Dialog body content.</p>
      </Modal>

      <ConfirmDialog
        open={confirmOpen}
        onOpenChange={setConfirmOpen}
        title="Reject this document?"
        description="This action is recorded in the audit log."
        confirmLabel="Reject"
        tone="destructive"
        onConfirm={handleConfirm}
      >
        <p>Provide a short reason before confirming.</p>
      </ConfirmDialog>
    </main>
  )
}
