import type { Permission, UserView } from '../api/types'

/**
 * Whether to show a control. Only a convenience: the backend's @PreAuthorize still decides,
 * so hiding a button is never the security check.
 */
export function can(user: UserView | null, permission: Permission): boolean {
  return user?.permissions.includes(permission) ?? false
}
