// Display helpers shared by the pages.

const dateTime = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' })

export function formatDateTime(iso: string): string {
  return dateTime.format(new Date(iso))
}

export function plural(n: number, one: string, many = one + 's'): string {
  return `${n} ${n === 1 ? one : many}`
}

const GENDER: Record<string, string> = { MALE: 'Male', FEMALE: 'Female', OTHER: 'Other' }

/** The backend sends the Gender enum name (MALE, FEMALE, OTHER, UNKNOWN). */
export function genderLabel(code: string): string {
  return GENDER[code] ?? 'Unknown'
}
