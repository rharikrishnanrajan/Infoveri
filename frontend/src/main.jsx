import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router-dom'
import '@fontsource-variable/inter'
import './styles/index.css'
import { AppProviders } from './app/AppProviders.jsx'
import { router } from './app/router.jsx'

async function enableDevMocks() {
  if (!import.meta.env.DEV || import.meta.env.VITE_USE_MOCKS !== 'true') return
  const [{ network }, { handlers }] = await Promise.all([
    import('virtual:msw'),
    import('./mocks/handlers.js'),
  ])
  network.configure({ handlers })
  await network.enable()
}

enableDevMocks()
  .catch((error) => {
    console.error('[mocks] Failed to start the development mock API:', error)
  })
  .finally(() => {
    createRoot(document.getElementById('root')).render(
      <StrictMode>
        <AppProviders>
          <RouterProvider router={router} />
        </AppProviders>
      </StrictMode>,
    )
  })
