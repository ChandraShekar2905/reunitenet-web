import type { Role } from '../api/types'

/**
 * Public demo accounts, shown only when their password is set at build time (VITE_DEMO_*_PASSWORD).
 * One click signs in. The passwords live in the hosting environment, never in the code. Admin is deliberately never listed.
 */
export const DEMO_ACCOUNTS = [
  { role: 'COORDINATOR' as Role, label: 'Coordinator', username: 'coordinator',
    can: 'Confirms matches, imports facility lists and reads the audit trail.',
    password: import.meta.env.VITE_DEMO_COORDINATOR_PASSWORD as string | undefined },
  { role: 'VOLUNTEER' as Role, label: 'Volunteer', username: 'volunteer',
    can: 'Files reports, searches for matches and asks for a review.',
    password: import.meta.env.VITE_DEMO_VOLUNTEER_PASSWORD as string | undefined },
].filter((a): a is typeof a & { password: string } => !!a.password)

/** Whether visitors sign in with this account, so changing it would break the demo for them. */
export function isDemoAccount(username: string): boolean {
  return DEMO_ACCOUNTS.some(a => a.username === username)
}
