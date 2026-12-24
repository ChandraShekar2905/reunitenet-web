// Display helpers shared by the pages.
import type { Role } from './api/types'

const dateTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })

export function formatDateTime(iso: string): string {
  return dateTime.format(new Date(iso))
}

const relative = new Intl.RelativeTimeFormat(undefined, { numeric: 'auto', style: 'short' })
const dateOnly = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' })

/** "5 min. ago", "yesterday", and after a week the date itself. */
export function formatAgo(iso: string): string {
  const minutes = Math.round((Date.now() - new Date(iso).getTime()) / 60_000)
  if (minutes < 1) return 'Just now'
  if (minutes < 60) return relative.format(-minutes, 'minute')
  const hours = Math.round(minutes / 60)
  if (hours < 24) return relative.format(-hours, 'hour')
  const days = Math.round(hours / 24)
  return days < 7 ? relative.format(-days, 'day') : dateOnly.format(new Date(iso))
}

export function plural(n: number, one: string, many = one + 's'): string {
  return `${n} ${n === 1 ? one : many}`
}

const GENDER: Record<string, string> = { MALE: 'Male', FEMALE: 'Female', OTHER: 'Other' }

/** The backend sends the Gender enum name (MALE, FEMALE, OTHER, UNKNOWN). */
export function genderLabel(code: string): string {
  return GENDER[code] ?? 'Unknown'
}

const ROLE: Record<Role, string> = { ADMIN: 'Administrator', COORDINATOR: 'Coordinator', VOLUNTEER: 'Volunteer' }

export function roleLabel(role: Role | null): string {
  return role ? ROLE[role] : '—'
}
