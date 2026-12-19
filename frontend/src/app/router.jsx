import { lazy, Suspense } from 'react'
import { createBrowserRouter } from 'react-router-dom'
import FoundationPreview from './FoundationPreview.jsx'
import RootRoute from './RootRoute.jsx'

const DevComponentPreview = import.meta.env.DEV ? lazy(() => import('./ComponentPreview.jsx')) : null
const DevLayoutPreview = import.meta.env.DEV ? lazy(() => import('./LayoutPreview.jsx')) : null

const devRoutes = import.meta.env.DEV
  ? [
      {
        path: '/dev/components',
        element: (
          <Suspense fallback={null}>
            <DevComponentPreview />
          </Suspense>
        ),
      },
      {
        path: '/dev/layouts',
        element: (
          <Suspense fallback={null}>
            <DevLayoutPreview />
          </Suspense>
        ),
      },
    ]
  : []

export const router = createBrowserRouter([
  {
    element: <RootRoute />,
    children: [
      { path: '/', element: <FoundationPreview /> },
      ...devRoutes,
      { path: '*', element: <FoundationPreview /> },
    ],
  },
])
