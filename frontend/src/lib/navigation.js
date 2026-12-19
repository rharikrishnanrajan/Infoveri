import {
  Archive,
  BarChart3,
  CheckSquare,
  FileText,
  FolderKanban,
  LayoutDashboard,
  ScrollText,
  Search,
  Share2,
  UserCircle,
  Users,
} from 'lucide-react'

const DASHBOARD_ITEM = { key: 'dashboard', to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true }
const CASES_ITEM = { key: 'cases', to: '/cases', label: 'Cases', icon: FolderKanban }
const DOCUMENTS_ITEM = {
  key: 'documents',
  to: '/documents/upload',
  label: 'Documents',
  icon: FileText,
  activePrefixes: ['/documents'],
}
const SEARCH_ITEM = { key: 'search', to: '/search', label: 'Search', icon: Search }
const AUDIT_ITEM = {
  key: 'audit',
  to: '/audit',
  label: 'Audit log',
  mobileLabel: 'Audit',
  icon: ScrollText,
  permission: 'canViewAudit',
}
const APPROVALS_ITEM = { key: 'approvals', to: '/approvals', label: 'Approvals', icon: CheckSquare }
const SHARED_ITEM = { key: 'shared', to: '/shared', label: 'Shared with me', icon: Share2 }
const REPORTS_ITEM = {
  key: 'reports',
  to: '/reports',
  label: 'Reports',
  icon: BarChart3,
  permission: 'canViewReports',
}
const RETENTION_ITEM = { key: 'retention', to: '/retention', label: 'Retention', icon: Archive }
const USERS_ITEM = {
  key: 'users',
  to: '/admin/users',
  label: 'Users and roles',
  icon: Users,
  permission: 'canManageUsers',
}
const PROFILE_ITEM = { key: 'profile', to: '/profile', label: 'Profile', icon: UserCircle }

export const SIDEBAR_BEFORE_DOCUMENTS = [DASHBOARD_ITEM, CASES_ITEM]
export const DOCUMENTS_NAV_ITEM = DOCUMENTS_ITEM
export const DOCUMENT_SUB_ITEMS = [APPROVALS_ITEM, SHARED_ITEM]
export const SIDEBAR_AFTER_DOCUMENTS = [
  SEARCH_ITEM,
  AUDIT_ITEM,
  REPORTS_ITEM,
  RETENTION_ITEM,
  USERS_ITEM,
]
export const MOBILE_BOTTOM_ITEMS = [DASHBOARD_ITEM, CASES_ITEM, DOCUMENTS_ITEM, SEARCH_ITEM, AUDIT_ITEM]
export const MORE_SHEET_ITEMS = [APPROVALS_ITEM, SHARED_ITEM, REPORTS_ITEM, RETENTION_ITEM, USERS_ITEM, PROFILE_ITEM]
export const PROFILE_NAV_ITEM = PROFILE_ITEM

export function canSeeNavItem(permissions, item) {
  if (!item?.permission) return true
  return Boolean(permissions?.[item.permission])
}

export function matchesNavItem(pathname, item) {
  if (!pathname) return false
  if (item.end) return pathname === item.to
  if (item.activePrefixes?.some((prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`))) {
    return true
  }
  return pathname === item.to || pathname.startsWith(`${item.to}/`)
}

const STATIC_PAGE_TITLES = {
  '/': 'Dashboard',
  '/cases': 'Cases',
  '/cases/new': 'Create case',
  '/documents/upload': 'Upload document',
  '/search': 'Search',
  '/approvals': 'Approvals',
  '/shared': 'Shared with me',
  '/audit': 'Audit log',
  '/reports': 'Reports',
  '/retention': 'Retention and legal hold',
  '/admin/users': 'Users and roles',
  '/profile': 'Profile and security',
  '/accept-terms': 'Accept terms',
}

export function getPageTitle(pathname) {
  if (!pathname || pathname === '/') return 'Dashboard'
  if (STATIC_PAGE_TITLES[pathname]) return STATIC_PAGE_TITLES[pathname]
  if (/^\/cases\/[^/]+\/?$/.test(pathname)) return 'Case details'
  if (/^\/documents\/[^/]+\/?$/.test(pathname)) return 'Document details'
  return 'Page'
}
