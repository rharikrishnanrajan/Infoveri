import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router-dom'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { AppProviders } from '../../app/AppProviders.jsx'
import { appRoutes } from '../../app/router.jsx'
import { queryClient } from '../../app/queryClient.js'
import { MOCK_IDS } from '../../mocks/data.js'
import { resetMockState } from '../../mocks/handlers.js'
import { server } from '../../mocks/server.js'
import { saveSession } from '../../lib/session.js'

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

function statValue(label) {
  const labelElement = within(screen.getByRole('main')).getByText(label)
  return within(labelElement.parentElement).getByText(/\S/, {
    selector: 'p:not(:first-child)',
  })
}

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }))
beforeEach(() => resetMockState())
afterEach(() => {
  server.resetHandlers()
  queryClient.clear()
})
afterAll(() => server.close())

describe('dashboard', () => {
  it('shows caller stats, recent documents and readable recent activity', async () => {
    const user = userEvent.setup()
    signIn(MOCK_IDS.USERS.admin)
    const { router } = renderApp(['/'])

    expect(await screen.findByRole('heading', { name: 'Dashboard' })).toBeInTheDocument()
    expect(await screen.findByText('100% passed')).toBeInTheDocument()
    expect(statValue('Active cases')).toHaveTextContent('10')
    expect(statValue('Documents')).toHaveTextContent('8')
    expect(statValue('Pending approvals')).toHaveTextContent('2')

    expect(await screen.findByText('Forensic analysis report')).toBeInTheDocument()
    expect(
      await screen.findByText('Rohan Mehta uploaded a new version of Forensic analysis report v2'),
    ).toBeInTheDocument()
    expect(screen.getByText('Priya Nair approved FIR-2026-0148')).toBeInTheDocument()

    await user.type(screen.getByLabelText('Search'), 'vendor')
    await user.keyboard('{Enter}')
    await waitFor(() => expect(router.state.location.pathname).toBe('/search'))
    expect(router.state.location.search).toBe('?q=vendor')
  })
})
