import { useMemo } from 'react'
import { casePermissions, rolePermissions } from '../lib/permissions.js'
import { useAuth } from './useAuth.js'

export function usePermissions(caseAccess = null) {
  const { user } = useAuth()
  const role = user?.role ?? null
  const accessLevel =
    typeof caseAccess === 'string'
      ? caseAccess
      : (caseAccess?.accessLevel ?? caseAccess?.access ?? null)

  return useMemo(
    () => ({
      ...rolePermissions(role),
      ...casePermissions(accessLevel),
    }),
    [role, accessLevel],
  )
}
