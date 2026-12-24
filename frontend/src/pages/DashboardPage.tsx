import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { ApiError, api } from '../api/client'
import type { AlertView, CaseSummary } from '../api/types'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { AlertList } from '../components/AlertList'
import { DownloadMenu } from '../components/DownloadMenu'
import { LoadingRows } from '../components/LoadingRows'
import { PageHeader } from '../components/PageHeader'
import { StatusMarker } from '../components/StatusMarker'
import { usePageTitle } from '../components/usePageTitle'
import { formatAgo, formatDateTime, plural } from '../format'

const ALERTS_SHOWN = 5

/** The ways to narrow the list. "Waiting for review" is not a status of its own: it is part of Possible Match. */
const FILTERS: { key: string; label: string; dot?: string; counted?: boolean; test: (c: CaseSummary) => boolean }[] = [
  { key: 'open', label: 'Open', dot: 'OPEN', counted: true, test: c => c.status === 'OPEN' },
  { key: 'possible', label: 'Possible Match', dot: 'POSSIBLE_MATCH', counted: true, test: c => c.status === 'POSSIBLE_MATCH' },
  { key: 'review', label: 'Waiting for review', counted: true, test: c => c.awaitingReview },
  { key: 'confirmed', label: 'Confirmed', dot: 'CONFIRMED', test: c => c.status === 'CONFIRMED' },
  { key: 'reunited', label: 'Reunited', dot: 'REUNITED', counted: true, test: c => c.status === 'REUNITED' },
]

/** Lower comes first: a requested review, then cases to decide on, to search for, to close, and the finished ones. */
const attention = (c: CaseSummary) => c.awaitingReview ? 0
  : { POSSIBLE_MATCH: 1, OPEN: 2, CONFIRMED: 3, REUNITED: 4 }[c.status]

/** What needs someone first; within that priority cases, then the latest change. ISO times sort as text. */
const byAttention = (a: CaseSummary, b: CaseSummary) => attention(a) - attention(b)
  || Number(b.priority) - Number(a.priority)
  || (b.updatedAt ?? '').localeCompare(a.updatedAt ?? '')

/** Counts, new matches found by imports, then the cases, narrowed by status and by name or case number. */
export function DashboardPage() {
  usePageTitle('Cases')
  const { user } = useAuth()
  const navigate = useNavigate()
  // The filters live in the address (?status=open&q=maria), so refresh, Back and shared links keep them.
  const [params, setParams] = useSearchParams()
  const query = params.get('q') ?? ''
  const filter = FILTERS.find(f => f.key === params.get('status'))
  const [cases, setCases] = useState<CaseSummary[] | null>(null)
  const [alerts, setAlerts] = useState<AlertView[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<CaseSummary[]>('/api/cases')
      .then(setCases)
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'Could not load cases.'))
    api<AlertView[]>('/api/alerts').then(setAlerts).catch(() => {})      // the case list still works without them
  }, [])

  /** Changing the status can be undone with Back; typing only replaces the address, or Back would undo letter by letter. */
  const setParam = (key: 'q' | 'status', value: string) => setParams(prev => {
    const next = new URLSearchParams(prev)
    if (value) next.set(key, value)
    else next.delete(key)
    return next
  }, { replace: key === 'q' })

  // An alert matters until someone decides: confirming or rejecting moves the case out of Possible Match.
  const undecided = new Set(cases?.filter(c => c.status === 'POSSIBLE_MATCH').map(c => c.caseId))
  const pending = alerts.filter(a => a.caseId !== null && undecided.has(a.caseId))

  const wanted = query.trim().toLowerCase()
  const shown = cases?.filter(c => (!filter || filter.test(c))
    && (c.fullName.toLowerCase().includes(wanted) || c.caseId.toLowerCase().includes(wanted))).sort(byAttention) ?? []
  const narrowed = !!filter || wanted !== ''
  const fromList = { list: params.toString() }      // lets the case page's back link return to this same view

  return (
    <div className="container page-body">
      <PageHeader title="Cases"
                  actions={can(user, 'EXPORT_REPORTS') && <DownloadMenu path="/api/statistics/export" label="Download statistics" />}>
        <p className="page-lead">Every missing-person report, from filing to reunion.</p>
      </PageHeader>

      <div className="stats" role="group" aria-label="Filter cases by count">
        {FILTERS.filter(f => f.counted).map(f => (
          <button key={f.key} type="button" className="stat" aria-pressed={filter === f}
                  onClick={() => setParam('status', filter === f ? '' : f.key)}>
            <span className="stat-number">{cases ? cases.filter(f.test).length : '–'}</span>
            <span className={f.dot ? `status status-${f.dot}` : 'stat-label'}>{f.label}</span>
          </button>
        ))}
      </div>

      {pending.length > 0 && (
        <section>
          <div className="section-head">
            <div className="row">
              <h2 className="heading-sm">New matches from imports</h2>
              <span className="label-mono muted">
                {pending.length > ALERTS_SHOWN ? `Newest ${ALERTS_SHOWN} of ${pending.length}` : plural(pending.length, 'alert')}
              </span>
            </div>
          </div>
          <AlertList alerts={pending.slice(0, ALERTS_SHOWN)} />
        </section>
      )}

      <section>
        <div className="section-head">
          <div className="row">
            <h2 className="heading-sm">{filter ? filter.label : 'All cases'}</h2>
            {cases && (
              <span className="label-mono muted" role="status">
                {narrowed ? `${shown.length} of ${plural(cases.length, 'case')}` : plural(cases.length, 'case')}
              </span>
            )}
            {shown.length > 1 && <span className="caption muted">Needs attention first</span>}
          </div>
          <div className="filters">
            <input type="search" className="input" aria-label="Search by name or case ID" placeholder="Name or case ID"
                   value={query} onChange={e => setParam('q', e.target.value)} />
            <select className="input" aria-label="Status" value={filter?.key ?? ''} onChange={e => setParam('status', e.target.value)}>
              <option value="">All statuses</option>
              {FILTERS.map(f => <option key={f.key} value={f.key}>{f.label}</option>)}
            </select>
          </div>
        </div>

        {error && <p className="notice notice-error" role="alert" style={{ marginTop: 'var(--space-md)' }}>{error}</p>}
        {!cases && !error && <LoadingRows label="Loading cases" />}
        {cases?.length === 0 && (
          <p className="empty lead-serif muted">No cases yet. A case opens when someone files a missing-person report.</p>
        )}
        {cases && cases.length > 0 && shown.length === 0 && (
          <div className="empty stack">
            <p className="lead-serif muted">No cases match these filters.</p>
            <div><button type="button" className="btn btn-small" onClick={() => setParams({})}>Clear filters</button></div>
          </div>
        )}
        {shown.length > 0 && (
          <table className="table case-table">
            <thead>
              <tr><th>Case</th><th>Missing person</th><th>Status</th><th className="right">Candidates</th><th className="right">Best score</th><th>Updated</th></tr>
            </thead>
            <tbody>
              {shown.map(c => (
                <tr key={c.caseId} className="clickable" onClick={() => navigate(`/cases/${c.caseId}`, { state: fromList })}>
                  <td className="num case-id">{c.caseId}</td>
                  <td className="case-name">
                    <div className="row" style={{ gap: 'var(--space-xs)' }}>
                      {/* The row is clickable too; without stopPropagation one click would open the case twice */}
                      <Link to={`/cases/${c.caseId}`} state={fromList} onClick={e => e.stopPropagation()}>{c.fullName}</Link>
                      {c.priority && <span className="tag">Priority</span>}
                      {c.awaitingReview && <span className="tag tag-strong">Review requested</span>}
                    </div>
                  </td>
                  <td className="case-status"><StatusMarker status={c.status} label={c.statusLabel} /></td>
                  <td className="num right" data-label="Candidates">{c.candidates}</td>
                  <td className="num right" data-label="Best">{c.bestScorePercent === null ? '—' : `${c.bestScorePercent}%`}</td>
                  <td className="caption case-updated" data-label="Updated" title={c.updatedAt ? formatDateTime(c.updatedAt) : undefined}>
                    {c.updatedAt ? formatAgo(c.updatedAt) : '—'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}
