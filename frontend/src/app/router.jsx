import { createBrowserRouter } from 'react-router-dom'
import FoundationPreview from './FoundationPreview.jsx'
import RootRoute from './RootRoute.jsx'

export const router = createBrowserRouter([
  {
    element: <RootRoute />,
    children: [
      { path: '/', element: <FoundationPreview /> },
      { path: '*', element: <FoundationPreview /> },
    ],
  },
])
