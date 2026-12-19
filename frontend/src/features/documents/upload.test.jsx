import { render, screen, waitFor, fireEvent } from '@testing-library/react'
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

beforeAll(() => server.listen({ onUnhandledRequest: 'error' }))
beforeEach(() => resetMockState())
afterEach(() => {
  server.resetHandlers()
  queryClient.clear()
})
afterAll(() => server.close())

describe('document upload validation', () => {
  it('rejects files over 50 MB inline', async () => {
    const user = userEvent.setup()
    signIn(MOCK_IDS.USERS.admin)
    renderApp(['/documents/upload'])

    expect(await screen.findByRole('heading', { name: 'Upload document' })).toBeInTheDocument()

    const largeFile = new File(['x'.repeat(51 * 1024 * 1024)], 'large.pdf', {
      type: 'application/pdf',
    })
    await user.upload(screen.getByLabelText(/Choose file/i), largeFile)

    await waitFor(() =>
      expect(screen.getByRole('alert')).toHaveTextContent(/File is too large/),
    )
  })

  it('rejects unsupported file types inline', async () => {
    signIn(MOCK_IDS.USERS.admin)
    renderApp(['/documents/upload'])

    expect(await screen.findByRole('heading', { name: 'Upload document' })).toBeInTheDocument()

    const input = screen.getByLabelText(/Choose file/i)
    const exeFile = new File(['dummy'], 'malware.exe', { type: 'application/x-msdownload' })
    fireEvent.change(input, { target: { files: [exeFile] } })

    await waitFor(() =>
      expect(screen.getByRole('alert')).toHaveTextContent(/File type not allowed/),
    )
  })

  it('accepts a valid PDF file', async () => {
    const user = userEvent.setup()
    signIn(MOCK_IDS.USERS.admin)
    renderApp(['/documents/upload'])

    expect(await screen.findByRole('heading', { name: 'Upload document' })).toBeInTheDocument()

    const pdfFile = new File(['%PDF-1.4'], 'report.pdf', { type: 'application/pdf' })
    await user.upload(screen.getByLabelText(/Choose file/i), pdfFile)

    await waitFor(() =>
      expect(screen.getByText('report.pdf')).toBeInTheDocument(),
    )
    // Upload button should be disabled until case and title are filled
    expect(screen.getByRole('button', { name: 'Upload' })).toBeDisabled()
  })
})
