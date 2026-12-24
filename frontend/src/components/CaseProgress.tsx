import type { CaseStatus } from '../api/types'

const STEPS: { status: CaseStatus; label: string }[] = [
  { status: 'OPEN', label: 'Open' },
  { status: 'POSSIBLE_MATCH', label: 'Possible Match' },
  { status: 'CONFIRMED', label: 'Confirmed' },
  { status: 'REUNITED', label: 'Reunited' },
]

/**
 * Where the case is in its lifecycle: the State pattern's four states, in order, with the current one marked.
 * Reached steps take their status's colour, the same as its dot elsewhere.
 */
export function CaseProgress({ status }: { status: CaseStatus }) {
  const current = STEPS.findIndex(s => s.status === status)
  return (
    <ol className="progress" aria-label="Case progress">
      {STEPS.map((s, i) => (
        <li key={s.status} className={i <= current ? `reached status-${s.status}` : undefined} aria-current={i === current ? 'step' : undefined}>
          {s.label}
        </li>
      ))}
    </ol>
  )
}
