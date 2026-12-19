import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router-dom'
import { afterAll, afterEach, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { AppProviders } from '../../app/AppProviders.jsx'
import { appRoutes } from '../../app/router.jsx'
import { queryClient } from '../../app/queryClient.js'
import { resetMockState } from '../../mocks/handlers.js'
import { server } from '../../mocks/server.js'
import { saveSession } from '../../lib/session.js'

const OFFICER_ID = '22222222-2222-4222-8222-222222222222'

function renderApp(initialEntries = ['/']) {
  const router = createMemoryRouter(appRoutes, { initialEntries })
  const result = render(
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>,
  )
  return { router, ...result }
}

describe('login and legal gate', () => {
  beforeAll(() => server.listen({ onUnhandledRequest: 'error' }))
  afterEach(() => {
    server.resetHandlers()
    queryClient.clear()
  })
  afterAll(() => server.close())
  beforeEach(() => resetMockState())

  it('redirects anonymous users to login and returns to the requested page after login', async () => {
    const user = userEvent.setup()
    const { router } = renderApp(['/profile'])

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
    await user.type(screen.getByLabelText('Email or badge ID'), 'officer@infoveri.test')
    await user.type(screen.getByLabelText('Password'), 'Officer@12345')
    await user.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'Before you continue' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/accept-terms')

    const continueButton = await screen.findByRole('button', { name: 'Continue' })
    expect(continueButton).toBeDisabled()
    await user.click(screen.getByRole('checkbox'))
    expect(continueButton).toBeEnabled()
    await user.click(continueButton)

    expect(await screen.findByRole('heading', { name: 'Profile and security' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/profile')
  })

  it('shows invalid credentials inline without redirecting', async () => {
    const user = userEvent.setup()
    const { router } = renderApp(['/login'])

    await screen.findByRole('heading', { name: 'Sign in' })
    await user.type(screen.getByLabelText('Email or badge ID'), 'admin@infoveri.test')
    await user.type(screen.getByLabelText('Password'), 'wrong-password')
    await user.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid credentials')
    expect(router.state.location.pathname).toBe('/login')
    expect(screen.getByLabelText('Email or badge ID')).toHaveValue('admin@infoveri.test')
  })

  it('shows a locked account error inline', async () => {
    const user = userEvent.setup()
    renderApp(['/login'])

    await screen.findByRole('heading', { name: 'Sign in' })
    await user.type(screen.getByLabelText('Email or badge ID'), 'locked@infoveri.test')
    await user.type(screen.getByLabelText('Password'), 'anything')
    await user.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Account locked due to 5 failed login attempts. Try again in 15 minutes.',
    )
  })

  it('toggles password visibility', async () => {
    const user = userEvent.setup()
    renderApp(['/login'])
    await screen.findByRole('heading', { name: 'Sign in' })
    const passwordInput = screen.getByLabelText('Password')
    expect(passwordInput).toHaveAttribute('type', 'password')
    await user.click(screen.getByRole('button', { name: 'Show password' }))
    expect(passwordInput).toHaveAttribute('type', 'text')
    await user.click(screen.getByRole('button', { name: 'Hide password' }))
    expect(passwordInput).toHaveAttribute('type', 'password')
  })

  it('sends accepted users directly to the requested protected page', async () => {
    const user = userEvent.setup()
    const { router } = renderApp(['/login'])

    await screen.findByRole('heading', { name: 'Sign in' })
    await user.type(screen.getByLabelText('Email or badge ID'), 'ADM-001')
    await user.type(screen.getByLabelText('Password'), 'Admin@12345')
    await user.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'Dashboard' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
  })

  it('sends a restored session that has not accepted terms to the legal gate', async () => {
    saveSession({ token: `mock-token-${OFFICER_ID}`, expiresAt: new Date(Date.now() + 3600_000).toISOString() })
    const { router } = renderApp(['/profile'])

    expect(await screen.findByRole('heading', { name: 'Before you continue' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/accept-terms')
  })

  it('redirects accepted users away from the legal gate', async () => {
    saveSession({
      token: 'mock-token-11111111-1111-4111-8111-111111111111',
      expiresAt: new Date(Date.now() + 3600_000).toISOString(),
    })
    const { router } = renderApp(['/accept-terms'])

    await waitFor(() => expect(router.state.location.pathname).toBe('/'))
    expect(await screen.findByRole('heading', { name: 'Dashboard' })).toBeInTheDocument()
  })

  it('shows the same confirmation for known and unknown emails on forgot password', async () => {
    const confirmation =
      "If an account exists for that email address, we've sent a link to reset your password. The link expires in 30 minutes."

    const first = userEvent.setup()
    const firstRender = renderApp(['/forgot-password'])
    await screen.findByRole('heading', { name: 'Reset password' })
    await first.type(screen.getByLabelText('Email'), 'officer@infoveri.test')
    await first.click(screen.getByRole('button', { name: 'Send reset link' }))
    expect(await screen.findByText(confirmation)).toBeInTheDocument()
    firstRender.unmount()

    const second = userEvent.setup()
    renderApp(['/forgot-password'])
    await screen.findByRole('heading', { name: 'Reset password' })
    await second.type(screen.getByLabelText('Email'), 'nobody@infoveri.test')
    await second.click(screen.getByRole('button', { name: 'Send reset link' }))
    expect(await screen.findByText(confirmation)).toBeInTheDocument()
  })

  it('shows an inline error for an invalid reset token', async () => {
    const user = userEvent.setup()
    renderApp(['/reset-password?token=expired'])

    await screen.findByRole('heading', { name: 'Set password' })
    await user.type(screen.getByLabelText('New password'), 'NewPassword1!')
    await user.type(screen.getByLabelText('Confirm password'), 'NewPassword1!')
    await user.click(screen.getByRole('button', { name: 'Set password' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'This link is invalid or has expired. Request a new link to continue.',
    )
  })

  it('explains when a reset or invite link has no token', async () => {
    renderApp(['/reset-password'])
    expect(await screen.findByRole('alert')).toHaveTextContent('This link is missing its token.')
  })
})
