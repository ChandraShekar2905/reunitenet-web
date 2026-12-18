import type { CaseStatus } from '../api/types'

/** A small muted dot, always next to the status's text label. */
export function StatusMarker({ status, label }: { status: CaseStatus; label: string }) {
  return <span className={`status status-${status}`}>{label}</span>
}
