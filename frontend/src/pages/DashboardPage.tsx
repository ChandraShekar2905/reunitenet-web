import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { ApiError, api } from '../api/client'
import type { CaseSummary } from '../api/types'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { StatusMarker } from '../components/StatusMarker'
import { plural } from '../format'

/** Every case, newest last, with its status and best candidate score. */
export function DashboardPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [cases, setCases] = useState<CaseSummary[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<CaseSummary[]>('/api/cases')
      .then(setCases)
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'Could not load cases.'))
  }, [])

  const firstName = user?.fullName.split(' ')[0]
  const active = cases?.filter(c => c.status === 'OPEN' || c.status === 'POSSIBLE_MATCH').length ?? 0
  const awaiting = cases?.filter(c => c.awaitingReview).length ?? 0

  return (
    <div className="container page-body">
      <h1 className="statement" style={{ maxWidth: 900 }}>
        <span className="lead">Welcome back, {firstName}. </span>
        <span className="rest">
          {cases === null ? 'Loading your cases.'
            : `${plural(active, 'case')} still need${active === 1 ? 's' : ''} a match, and ${plural(awaiting, 'match', 'matches')} ${awaiting === 1 ? 'is' : 'are'} waiting for review.`}
        </span>
      </h1>

      <section>
        <div className="section-head">
          <div className="row">
            <h2 className="heading-sm">Cases</h2>
            {cases && <span className="label-mono muted">{plural(cases.length, 'case')}</span>}
          </div>
          {can(user, 'FILE_REPORT') && <Link to="/reports/new" className="btn btn-primary">File a report</Link>}
        </div>

        {error && <p className="notice notice-error" role="alert" style={{ marginTop: 'var(--space-md)' }}>{error}</p>}
        {cases?.length === 0 && (
          <p className="empty lead-serif muted">No cases yet. A case opens when someone files a missing-person report.</p>
        )}
        {cases && cases.length > 0 && (
          <div className="table-scroll">
            <table className="table">
              <thead>
                <tr><th>Case</th><th>Missing person</th><th>Status</th><th>Candidates</th><th>Best score</th><th>Review</th></tr>
              </thead>
              <tbody>
                {cases.map(c => (
                  <tr key={c.caseId} className="clickable" onClick={() => navigate(`/cases/${c.caseId}`)}>
                    <td className="num">{c.caseId}</td>
                    <td>
                      <div className="row" style={{ gap: 'var(--space-xs)' }}>
                        <Link to={`/cases/${c.caseId}`} style={{ textDecoration: 'none' }}>{c.fullName}</Link>
                        {c.priority && <span className="tag">Priority</span>}
                      </div>
                    </td>
                    <td><StatusMarker status={c.status} label={c.statusLabel} /></td>
                    <td className="num">{c.candidates}</td>
                    <td className="num">{c.bestScorePercent === null ? '—' : `${c.bestScorePercent}%`}</td>
                    <td className="caption">{c.awaitingReview ? 'Requested' : ''}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  )
}
