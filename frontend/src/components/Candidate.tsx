import type { ReactNode } from 'react'
import type { CandidateView, ReportView } from '../api/types'
import { genderLabel } from '../format'
import { PersonFigure } from './PersonFigure'

/**
 * One candidate. Closed, it is a single line with the score; open, it compares what the family reported with
 * what the facility recorded, next to the score each matching strategy gave.
 */
export function Candidate({ m, report, incidentName, open, chosen, reviewRequested, actions }: {
  m: CandidateView
  report: ReportView
  incidentName: (id: string | null) => string | null
  open: boolean
  chosen: boolean
  reviewRequested: boolean
  actions: ReactNode
}) {
  return (
    <details className={`candidate${chosen ? ' chosen' : ''}`} open={open}>
      <summary>
        <PersonFigure age={m.age} />
        <span className="candidate-who">
          <span className="row" style={{ gap: 'var(--space-xs)' }}>
            <strong className="title-sm">{m.fullName}</strong>
            {chosen && <span className="tag">Confirmed</span>}
            {reviewRequested && <span className="tag">Review requested</span>}
          </span>
          <span className="caption muted">{m.recordId} · {m.facilityName}</span>
        </span>
        <span className="score-big" aria-label={`Score ${m.scorePercent} percent`}>{m.scorePercent}%</span>
      </summary>
      <div className="candidate-body">
        <Comparison m={m} report={report} incidentName={incidentName} />
        {actions && <div className="row">{actions}</div>}
      </div>
    </details>
  )
}

interface Row { label: string; reported: string | null; found: string | null; score: number | null }

function Comparison({ m, report: r, incidentName }: {
  m: CandidateView; report: ReportView; incidentName: (id: string | null) => string | null
}) {
  // The strategies name themselves, and the age one includes its tolerance: "Age Range (±2)".
  const score = (strategy: string) => Object.entries(m.breakdown).find(([name]) => name.startsWith(strategy))?.[1] ?? null
  const rows: Row[] = [
    { label: 'Name', reported: r.fullName, found: m.fullName, score: score('Phonetic Name') },
    { label: 'Age', reported: r.age?.toString() ?? null, found: m.age?.toString() ?? null, score: score('Age Range') },
    { label: 'Gender', reported: knownGender(r.gender), found: knownGender(m.gender), score: null },
    { label: 'Location', reported: r.lastKnownLocation, found: m.lastKnownLocation, score: score('Location') },
    { label: 'Description', reported: r.description, found: m.description, score: score('Description') },
    { label: 'Incident', reported: incidentName(r.incidentId), found: incidentName(m.incidentId), score: score('Incident') },
  ]
  const guessed = rows.some(x => x.score !== null && (!x.reported || !x.found))
  return (
    <>
      <table className="compare">
        <thead><tr><th>Detail</th><th>Reported</th><th>Found</th><th>Match</th></tr></thead>
        <tbody>
          {rows.map(x => (
            <tr key={x.label}>
              <th scope="row">{x.label}</th>
              <td data-label="Reported">{x.reported || <Missing />}</td>
              <td data-label="Found">{x.found || <Missing />}</td>
              <td className="compare-score">{x.score === null ? <span className="muted">Not scored</span> : <Score value={x.score} />}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {guessed && <p className="caption muted">When a detail is missing on either side, it gets a neutral score instead of zero.</p>}
    </>
  )
}

function Missing() {
  return <span className="muted">Not recorded</span>
}

function Score({ value }: { value: number }) {
  const pct = Math.round(value * 100)
  return (
    <span className="score">
      <span className="bar" aria-hidden="true"><span style={{ width: `${pct}%` }} /></span>
      <span className="num">{pct}%</span>
    </span>
  )
}

function knownGender(code: string): string | null {
  const label = genderLabel(code)
  return label === 'Unknown' ? null : label
}
