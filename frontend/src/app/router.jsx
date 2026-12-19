import { lazy, Suspense } from 'react'
import { createBrowserRouter } from 'react-router-dom'
import {
  AcceptTermsRoute,
  AppShellLayout,
  RequireAuth,
  RequireLegalAccepted,
} from './RouteGuards.jsx'
import RootRoute from './RootRoute.jsx'
import AcceptTermsPage from '../features/auth/AcceptTermsPage.jsx'
import LoginPage from '../features/auth/LoginPage.jsx'
import ForgotPasswordPage from '../features/auth/ForgotPasswordPage.jsx'
import ResetPasswordPage from '../features/auth/ResetPasswordPage.jsx'
import DashboardPage from '../features/dashboard/DashboardPage.jsx'
import CasesPage from '../features/cases/CasesPage.jsx'
import CreateCasePage from '../features/cases/CreateCasePage.jsx'
import CaseDetailPage from '../features/cases/CaseDetailPage.jsx'
import UploadDocumentPage from '../features/documents/UploadDocumentPage.jsx'
import DocumentDetailPage from '../features/documents/DocumentDetailPage.jsx'
import SearchPage from '../features/search/SearchPage.jsx'
import SharedWithMePage from '../features/shares/SharedWithMePage.jsx'
import ApprovalsPage from '../features/approvals/ApprovalsPage.jsx'
import AuditLogPage from '../features/audit/AuditLogPage.jsx'
import ReportsPage from '../features/reports/ReportsPage.jsx'
import RetentionPage from '../features/retention/RetentionPage.jsx'
import UsersPage from '../features/users/UsersPage.jsx'
import ForbiddenPage from '../features/errors/ForbiddenPage.jsx'
import NotFoundPage from '../features/errors/NotFoundPage.jsx'
import PrivacyPage from '../features/legal/PrivacyPage.jsx'
import TermsPage from '../features/legal/TermsPage.jsx'
import ProfilePage from '../features/profile/ProfilePage.jsx'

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

export const appRoutes = [
  {
    element: <RootRoute />,
    children: [
      { path: '/login', element: <LoginPage /> },
      { path: '/forgot-password', element: <ForgotPasswordPage /> },
      { path: '/reset-password', element: <ResetPasswordPage /> },
      { path: '/terms', element: <TermsPage /> },
      { path: '/privacy', element: <PrivacyPage /> },
      { path: '/403', element: <ForbiddenPage /> },
      {
        element: <RequireAuth />,
        children: [
          {
            element: <AcceptTermsRoute />,
            children: [{ path: '/accept-terms', element: <AcceptTermsPage /> }],
          },
          {
            element: <RequireLegalAccepted />,
            children: [
              {
                element: <AppShellLayout />,
                children: [
                  { path: '/', element: <DashboardPage /> },
                  { path: '/cases', element: <CasesPage /> },
                  { path: '/cases/new', element: <CreateCasePage /> },
                  { path: '/cases/:id', element: <CaseDetailPage /> },
                  { path: '/documents/upload', element: <UploadDocumentPage /> },
                  { path: '/documents/:id', element: <DocumentDetailPage /> },
                  { path: '/search', element: <SearchPage /> },
                  { path: '/shared', element: <SharedWithMePage /> },
                  { path: '/approvals', element: <ApprovalsPage /> },
                  { path: '/audit', element: <AuditLogPage /> },
                  { path: '/reports', element: <ReportsPage /> },
                  { path: '/retention', element: <RetentionPage /> },
                  { path: '/admin/users', element: <UsersPage /> },
                  { path: '/profile', element: <ProfilePage /> },
                ],
              },
            ],
          },
        ],
      },
      ...devRoutes,
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]

export const router = createBrowserRouter(appRoutes)
