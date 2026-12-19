import { useSearchParams } from 'react-router-dom'
import { ShieldCheck } from 'lucide-react'
import { AuthLayout } from './layouts/AuthLayout.jsx'
import { AppShell } from './layouts/AppShell.jsx'
import { LoadingScreen } from './layouts/LoadingScreen.jsx'
import { Button } from '../components/Button.jsx'
import { Card } from '../components/Card.jsx'
import { PageHeader } from '../components/PageHeader.jsx'
import { ROLE_NAMES } from '../lib/constants.js'
import { rolePermissions } from '../lib/permissions.js'

const VIEWS = [
  { key: 'shell', label: 'App shell' },
  { key: 'login', label: 'Login (split)' },
  { key: 'centered', label: 'Centered auth' },
  { key: 'loading', label: 'Loading' },
  { key: 'shell-officer', label: 'Shell (officer)' },
]

const MOCK_USERS = {
  shell: { fullName: 'Asha Rao', role: ROLE_NAMES.ADMIN },
  'shell-officer': { fullName: 'Rohan Mehta', role: ROLE_NAMES.INVESTIGATING_OFFICER },
}

function PreviewSwitcher({ view, onChange }) {
  return (
    <div className="relative z-50 flex flex-wrap gap-2 border-b border-border bg-surface-nav px-4 py-3">
      <span className="mr-2 self-center text-tag font-semibold tracking-[0.04em] text-text-muted uppercase">
        Dev only · layouts
      </span>
      {VIEWS.map((item) => (
        <Button
          key={item.key}
          size="sm"
          variant={view === item.key ? 'primary' : 'secondary'}
          onClick={() => onChange(item.key)}
        >
          {item.label}
        </Button>
      ))}
    </div>
  )
}

function ShellPreview({ user }) {
  const permissions = rolePermissions(user.role)
  return (
    <AppShell
      user={user}
      permissions={permissions}
      onLogout={() => {}}
      onOpenNotifications={() => {}}
      hasUnread
    >
      <div className="flex flex-col gap-4">
        <PageHeader
          title="Dashboard"
          subtitle="An overview of cases, documents and approvals."
          actions={
            <Button size="sm" variant="secondary">
              <ShieldCheck className="size-4" aria-hidden="true" />
              Verify
            </Button>
          }
        />
        <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
          {['Active cases', 'Documents', 'Pending approvals', 'Integrity checks'].map((label) => (
            <div
              key={label}
              className="rounded-card border border-border bg-gradient-to-b from-surface-top to-surface-bottom p-5 shadow-card"
            >
              <p className="text-small text-text-muted">{label}</p>
              <p className="mt-1 text-stat font-bold text-text">12</p>
            </div>
          ))}
        </div>
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
          <Card title="Main column" className="lg:col-span-2">
            <p className="text-body text-text-muted">
              Layout preview content. The page title, cards and tables for this area are built in the
              following steps.
            </p>
          </Card>
          <Card title="Side column">
            <p className="text-body text-text-muted">Layout preview content.</p>
          </Card>
        </div>
      </div>
    </AppShell>
  )
}

function LoginLayoutPreview() {
  return (
    <AuthLayout
      variant="split"
      hero={
        <div className="max-w-xl">
          <p className="text-tag font-semibold tracking-[0.16em] text-cyan uppercase">Infoveri</p>
          <h1 className="mt-4 text-hero-mobile font-bold text-text md:text-hero">
            Legal and investigation documents, protected end to end
          </h1>
          <p className="mt-4 text-body text-text-muted md:text-card-title">
            Secure case files, controlled access and a verifiable audit trail for every document.
          </p>
          <ul className="mt-6 hidden flex-col gap-3 md:flex">
            {[
              'Role-based access per case',
              'SHA-256 integrity checks and digital signatures',
              'Hash-chained audit log',
            ].map((line) => (
              <li key={line} className="flex items-start gap-3 text-body text-text">
                <span aria-hidden="true" className="mt-1.5 size-1.5 shrink-0 rounded-full bg-cyan" />
                {line}
              </li>
            ))}
          </ul>
        </div>
      }
    >
      <Card title="Sign in" description="Layout preview. The sign-in form is built in step 4.">
        <div className="flex flex-col gap-3">
          <div className="h-10 rounded-control border border-border-input bg-surface-nav" />
          <div className="h-10 rounded-control border border-border-input bg-surface-nav" />
          <div className="h-11 rounded-control bg-cyan" />
        </div>
      </Card>
    </AuthLayout>
  )
}

function CenteredLayoutPreview() {
  return (
    <AuthLayout>
      <Card title="Reset password" description="Layout preview. The form is built in step 4.">
        <div className="flex flex-col gap-3">
          <div className="h-10 rounded-control border border-border-input bg-surface-nav" />
          <div className="h-11 rounded-control bg-cyan" />
        </div>
      </Card>
    </AuthLayout>
  )
}

export default function LayoutPreview() {
  const [searchParams, setSearchParams] = useSearchParams()
  const requested = searchParams.get('view')
  const view = VIEWS.some((item) => item.key === requested) ? requested : 'shell'

  function handleChange(nextView) {
    setSearchParams({ view: nextView }, { replace: true })
  }

  return (
    <div className="min-h-screen">
      <PreviewSwitcher view={view} onChange={handleChange} />
      {view === 'shell' || view === 'shell-officer' ? (
        <ShellPreview user={MOCK_USERS[view]} />
      ) : null}
      {view === 'login' ? <LoginLayoutPreview /> : null}
      {view === 'centered' ? <CenteredLayoutPreview /> : null}
      {view === 'loading' ? <LoadingScreen /> : null}
    </div>
  )
}
