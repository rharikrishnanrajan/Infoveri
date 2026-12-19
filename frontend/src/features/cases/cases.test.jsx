import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router-dom'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { AppProviders } from '../../app/AppProviders.jsx'
import { appRoutes } from '../../app/router.jsx'
import { queryClient } from '../../app/queryClient.js'
import { MOCK_IDS } from '../../mocks/data.js'
import { resetMockState } from '../../mocks/handlers.js'
import { server } from '../../mocks/server.js'
import { saveSession } from '../../lib/session.js'

const downloadTextMock = vi.hoisted(() => vi.fn())

vi.mock('../../lib/download.js', () => ({
  downloadText: downloadTextMock,
  downloadBlob: vi.fn(),
}))

function signIn(userId) {
  saveSession({
    token: `mock-token-${userId}`,
    expiresAt: new Date(Date.now() + 3600_000).toISOString(),
  })
}

function renderApp(initialEntries = ['/']) {
  const router = createMemoryRouter(appRoutes, { initialEntries })
  const result = render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  )
  return { router, ...result }
}

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }))
beforeEach(() => resetMockState())
afterEach(() => {
  server.resetHandlers()
  queryClient.clear()
  downloadTextMock.mockReset()
})
afterAll(() => server.close())

describe('cases list', () => {
  it('keeps debounced filters and server paging in the URL', async () => {
    const user = userEvent.setup()
    signIn(MOCK_IDS.USERS.admin)
    const { router } = renderApp(['/cases'])

    expect(await screen.findByRole('heading', { name: 'Cases' })).toBeInTheDocument()
    expect(await screen.findByText('CR-2026-0148')).toBeInTheDocument()
    expect(screen.getByText(/Showing 1.10 of 12/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Next/ }))
    await waitFor(() => expect(router.state.location.search).toContain('page=1'))
    expect(await screen.findByText(/Showing 11.12 of 12/)).toBeInTheDocument()
    expect(screen.queryByText('CR-2026-0148')).not.toBeInTheDocument()

    await user.type(screen.getByLabelText('Search cases'), 'inflated')
    await waitFor(() => expect(router.state.location.search).toContain('q=inflated'), {
      timeout: 2000,
    })
    await waitFor(() => expect(router.state.location.search).not.toContain('page=1'))
    expect(await screen.findByText('CR-2026-0148')).toBeInTheDocument()
    expect(screen.queryByText('CR-2026-0160')).not.toBeInTheDocument()

    await user.selectOptions(screen.getByLabelText('Status'), 'CLOSED')
    await waitFor(() => expect(router.state.location.search).toContain('status=CLOSED'))
    expect(await screen.findByText('No cases match your filters')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Clear filters' }))
    await waitFor(() => expect(router.state.location.search).toBe(''))
    expect(await screen.findByText(/Showing 1.10 of 12/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Case no\./ }))
    await waitFor(() =>
      expect(decodeURIComponent(router.state.location.search)).toContain('sort=caseNumber,asc'),
    )
  })

  it('hides New case from users who cannot create cases', async () => {
    signIn(MOCK_IDS.USERS.auditor)
    renderApp(['/cases'])

    expect(await screen.findByRole('heading', { name: 'Cases' })).toBeInTheDocument()
    expect(await screen.findByText('CR-2026-0148')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: /New case/ })).not.toBeInTheDocument()
  })

  it('redirects an auditor away from the create case route', async () => {
    signIn(MOCK_IDS.USERS.auditor)
    const { router } = renderApp(['/cases/new'])

    expect(await screen.findByRole('heading', { name: 'Access denied' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/403')
  })
})

describe('create case', () => {
  it('validates fields, shows duplicate case numbers inline and keeps input on error', async () => {
    const user = userEvent.setup()
    signIn(MOCK_IDS.USERS.admin)
    const { router } = renderApp(['/cases/new'])

    expect(await screen.findByRole('heading', { name: 'Create case' })).toBeInTheDocument()
    await waitFor(() =>
      expect(screen.getByLabelText('Lead officer')).toHaveTextContent('Rohan Mehta'),
    )

    await user.click(screen.getByRole('button', { name: 'Create case' }))
    expect(await screen.findByText('Enter a case number')).toBeInTheDocument()
    expect(screen.getByText('Enter a case title')).toBeInTheDocument()
    expect(screen.getByText('Select a classification')).toBeInTheDocument()
    expect(screen.getByText('Select a lead officer')).toBeInTheDocument()

    await user.type(screen.getByLabelText('Case number'), 'CR-2026-0148')
    await user.type(screen.getByLabelText('Case title'), 'Vendor bribery inquiry')
    await user.selectOptions(screen.getByLabelText('Classification'), 'SECRET')
    await user.selectOptions(screen.getByLabelText('Lead officer'), MOCK_IDS.USERS.officer)
    await user.click(screen.getByRole('button', { name: 'Create case' }))

    expect(await screen.findByText('Case number already exists')).toBeInTheDocument()
    expect(screen.getByLabelText('Case title')).toHaveValue('Vendor bribery inquiry')
    expect(router.state.location.pathname).toBe('/cases/new')

    await user.clear(screen.getByLabelText('Case number'))
    await user.type(screen.getByLabelText('Case number'), 'CR-2026-9999')
    await user.click(screen.getByRole('button', { name: 'Create case' }))

    expect(await screen.findByRole('heading', { name: 'Case CR-2026-9999' })).toBeInTheDocument()
    await waitFor(() => expect(router.state.location.pathname).toMatch(/^\/cases\/[0-9a-f-]+$/))
  })
})

describe('case details', () => {
  it('lets an EDIT-level user manage the team, upload and export the custody report', async () => {
    const user = userEvent.setup()
    signIn(MOCK_IDS.USERS.admin)
    renderApp([`/cases/${MOCK_IDS.CASES.vendor}`])

    expect(await screen.findByRole('heading', { name: 'Case CR-2026-0148' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Upload document/ })).toBeInTheDocument()
    expect(await screen.findByText('FIR-2026-0148')).toBeInTheDocument()
    expect(screen.getByText('Witness statement - A. Kulkarni')).toBeInTheDocument()
    expect(screen.getByText('Pending approval')).toBeInTheDocument()
    expect(screen.getByText('Approved')).toBeInTheDocument()

    const teamSection = (await screen.findByRole('heading', { name: 'Case team' })).closest(
      'section',
    )
    expect(await within(teamSection).findByText('Priya Nair')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Add member' }))
    const addDialog = await screen.findByRole('dialog')
    await waitFor(() =>
      expect(within(addDialog).getByLabelText('Person')).toHaveTextContent('Vikram Shah'),
    )
    await user.selectOptions(within(addDialog).getByLabelText('Person'), MOCK_IDS.USERS.clerk)
    await user.selectOptions(within(addDialog).getByLabelText('Access level'), 'UPLOAD')
    await user.click(within(addDialog).getByRole('button', { name: 'Add member' }))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())

    const vikramRow = (await within(teamSection).findByText('Vikram Shah')).closest('li')
    const accessSelect = within(vikramRow).getByLabelText('Access')
    expect(accessSelect).toHaveValue('UPLOAD')
    await user.selectOptions(accessSelect, 'EDIT')
    await waitFor(() => expect(within(vikramRow).getByLabelText('Access')).toHaveValue('EDIT'))

    await user.click(screen.getByRole('button', { name: 'Remove Priya Nair from case' }))
    const confirmDialog = await screen.findByRole('dialog')
    await user.click(within(confirmDialog).getByRole('button', { name: 'Remove' }))
    await waitFor(() =>
      expect(within(teamSection).queryByText('Priya Nair')).not.toBeInTheDocument(),
    )

    downloadTextMock.mockClear()
    await user.click(screen.getByRole('button', { name: 'Export report' }))
    await waitFor(() => expect(downloadTextMock).toHaveBeenCalledTimes(1))
    const [json, filename] = downloadTextMock.mock.calls[0]
    expect(filename).toBe('CR-2026-0148-chain-of-custody.json')
    const report = JSON.parse(json)
    expect(report.case.caseNumber).toBe('CR-2026-0148')
    expect(report.documents).toHaveLength(4)
    expect(report.documents.every((item) => item.events.length > 0)).toBe(true)
  })

  it('sends users to Access denied when they open a case they cannot access', async () => {
    signIn(MOCK_IDS.USERS.forensic)
    const { router } = renderApp([`/cases/${MOCK_IDS.CASES.evidence}`])

    expect(await screen.findByRole('heading', { name: 'Access denied' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/403')
  })

  it('shows a read-only case to a VIEW member without secret documents or edit actions', async () => {
    signIn(MOCK_IDS.USERS.prosecutor)
    renderApp([`/cases/${MOCK_IDS.CASES.vendor}`])

    expect(await screen.findByRole('heading', { name: 'Case CR-2026-0148' })).toBeInTheDocument()
    expect(await screen.findByText('FIR-2026-0148')).toBeInTheDocument()
    expect(screen.queryByText('Witness statement - A. Kulkarni')).not.toBeInTheDocument()
    expect(screen.queryByRole('link', { name: /Upload document/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Add member' })).not.toBeInTheDocument()
    expect(
      screen.queryByRole('button', { name: /Remove .* from case/ }),
    ).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Export report' })).toBeInTheDocument()

    const teamSection = (await screen.findByRole('heading', { name: 'Case team' })).closest(
      'section',
    )
    expect(await within(teamSection).findByText('Priya Nair')).toBeInTheDocument()
    expect(within(teamSection).getByText('View')).toBeInTheDocument()
  })
})
