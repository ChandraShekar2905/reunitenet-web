import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { ApiError, api } from '../api/client'
import type { CandidateView, CaseResponse, ReferenceData, ReportView, SearchMode, SearchResponse, UserView } from '../api/types'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { AddSiblingForm } from '../components/AddSiblingForm'
import { CaseProgress } from '../components/CaseProgress'
import { DownloadButtons } from '../components/DownloadButtons'
import { FamilyEmails } from '../components/FamilyEmails'
import { LoadingRows } from '../components/LoadingRows'
import { PageHeader } from '../components/PageHeader'
import { Segmented } from '../components/Segmented'
import { StatusMarker } from '../components/StatusMarker'
import { formatDateTime, genderLabel, plural } from '../format'

const MODES: { value: SearchMode; label: string }[] = [
  { value: 'STANDARD', label: 'Standard' },
  { value: 'CHILD_PRIORITY', label: 'Child priority' },
]

/**
 * Going from one case to another (a sibling) keeps this route, so React would keep the old case's state.
 * The key makes each case a fresh component: no leftover search results or open form.
 */
export function CaseDetailPage() {
  const { caseId = '' } = useParams()
  return <CaseDetail key={caseId} caseId={caseId} />
}

/**
 * One case: the report, the region-widening search, candidates with their score breakdown,
 * and the lifecycle actions the case's current state and the user's role allow.
 */
function CaseDetail({ caseId }: { caseId: string }) {
  const navigate = useNavigate()
  const list = (useLocation().state as { list?: string } | null)?.list      // the list's filters, when we came from it
  const backLink = <Link to={list ? `/?${list}` : '/'} className="back-link">← All cases</Link>
  const { user } = useAuth()
  const [c, setCase] = useState<CaseResponse | null>(null)
  const [reference, setReference] = useState<ReferenceData | null>(null)
  const [search, setSearch] = useState<SearchResponse | null>(null)
  const [mode, setMode] = useState<SearchMode | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [addingSibling, setAddingSibling] = useState(false)

  useEffect(() => {
    api<CaseResponse>(`/api/cases/${caseId}`)
      .then(setCase)
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'Could not load the case.'))
    api<ReferenceData>('/api/reference').then(setReference).catch(() => {})
  }, [caseId])

  /** Runs one action, then shows the case as the server now has it. */
  const act = useCallback(async (action: () => Promise<unknown>) => {
    setBusy(true)
    setError(null)
    try {
      await action()
      setCase(await api<CaseResponse>(`/api/cases/${caseId}`))
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.')
    } finally {
      setBusy(false)
    }
  }, [caseId])

  if (!c) {
    return (
      <div className="container page-body">
        {backLink}
        {error ? <p className="notice notice-error" role="alert">{error}</p> : <LoadingRows label="Loading the case" />}
      </div>
    )
  }

  const r = c.report
  const isChild = r.age !== null && r.age < 18
  const chosenMode = mode ?? (isChild ? 'CHILD_PRIORITY' : 'STANDARD')
  const canSearch = can(user, 'SEARCH_MATCHES') && c.active
  const possible = c.status === 'POSSIBLE_MATCH'
  const regionName = reference?.regions.find(x => x.regionId === r.lastSeenRegionId)?.name ?? r.lastSeenRegionId
  const incidentName = reference?.incidents.find(x => x.incidentId === r.incidentId)?.name ?? r.incidentId

  const runSearch = () => act(async () => {
    setSearch(await api<SearchResponse>('/api/matches/search', { method: 'POST', body: { caseId, mode: chosenMode } }))
  })
  const post = (path: string, body?: unknown) => () => act(() => api(`/api/cases/${caseId}/${path}`, { method: 'POST', body }))

  return (
    <div className="container page-body">
      <PageHeader back={backLink}
                  title={<>{r.fullName} <StatusMarker status={c.status} label={c.statusLabel} />{c.priority && <span className="tag">Priority</span>}</>}
                  actions={
                    <>
                      {can(user, 'EXPORT_REPORTS') && <DownloadButtons path={`/api/cases/${caseId}/export`} label="Download" />}
                      {c.status === 'CONFIRMED' && can(user, 'MARK_REUNITED') && (
                        <button type="button" className="btn btn-primary" disabled={busy} onClick={post('reunite')}>Mark reunited</button>
                      )}
                    </>
                  }>
        <p className="page-lead">{describe(r)}</p>
        <p className="row caption muted">
          <span className="label-mono">{c.caseId}</span>
          {r.siblingOfCaseId && <Link to={`/cases/${r.siblingOfCaseId}`}>Sibling of {r.siblingOfCaseId}</Link>}
        </p>
      </PageHeader>

      <div className="stack">
        <CaseProgress status={c.status} />
        <p className="body-sm muted">{nextStep(c, user)}</p>
      </div>

      {error && <p className="notice notice-error" role="alert">{error}</p>}

      <div className="detail-grid">
        {/* ------------------------------------------------ candidates and search */}
        <section className="stack">
          <div className="section-head">
            <div className="row">
              <h2 className="heading-sm">Candidates</h2>
              <span className="label-mono muted">{plural(c.candidates.length, 'match', 'matches')}</span>
            </div>
            {possible && can(user, 'REJECT_MATCH') && (
              <button type="button" className="btn btn-small" disabled={busy} onClick={post('reject')}>Reject all</button>
            )}
          </div>

          {canSearch && (
            <div className="card stack" style={{ padding: 'var(--space-lg)' }}>
              <div className="row" style={{ justifyContent: 'space-between' }}>
                <Segmented name="search-mode" label="Search mode" options={MODES} value={chosenMode} onChange={setMode} />
                <button type="button" className="btn btn-primary" disabled={busy} onClick={runSearch}>
                  {busy ? 'Searching…' : c.candidates.length ? 'Search again' : 'Run match search'}
                </button>
              </div>
              <p className="caption muted">
                Starts in the region where the person was last seen and widens to nearby regions, then everywhere,
                until a strong match turns up.
              </p>
              {search && <SearchSteps search={search} />}
            </div>
          )}

          {c.candidates.length === 0 && (
            <p className="empty lead-serif muted">
              {c.status === 'OPEN' ? 'No candidates yet. Run a search to compare this report against every registered survivor.'
                : 'No candidates are stored for this case.'}
            </p>
          )}
          {c.candidates.map(m => (
            <Candidate key={m.recordId} m={m}
                       chosen={m.recordId === c.confirmedRecordId}
                       reviewRequested={m.recordId === c.reviewRequest?.recordId}
                       actions={possible && (
                         <>
                           {can(user, 'CONFIRM_MATCH') && (
                             <button type="button" className="btn btn-small" disabled={busy}
                                     onClick={post('confirm', { recordId: m.recordId })}>Confirm match</button>
                           )}
                           {can(user, 'REQUEST_REVIEW') && m.recordId !== c.reviewRequest?.recordId && (
                             <button type="button" className="btn btn-small" disabled={busy}
                                     onClick={post('review-request', { recordId: m.recordId })}>Request review</button>
                           )}
                         </>
                       )} />
          ))}
        </section>

        {/* ------------------------------------------------ report and history */}
        <aside className="stack case-side">
          {c.reviewRequest && (
            <p className="notice">
              Review requested by <strong>{c.reviewRequest.requestedBy}</strong> for {c.reviewRequest.recordId} ({Math.round(c.reviewRequest.score * 100)}%)
              on {formatDateTime(c.reviewRequest.requestedAt)}.
            </p>
          )}
          <div className="card stack" style={{ padding: 'var(--space-lg)' }}>
            <h2 className="title-sm">Report {r.reportId}</h2>
            <dl className="facts">
              <dt>Region</dt><dd>{regionName ?? '—'}</dd>
              <dt>Incident</dt><dd>{incidentName ?? '—'}</dd>
              <dt>Description</dt><dd>{r.description ?? '—'}</dd>
              <dt>Reporter</dt><dd>{r.reporterName}{r.relationship ? ` (${r.relationship})` : ''}</dd>
              {r.reporterPhone && <><dt>Phone</dt><dd>{r.reporterPhone}</dd></>}
              {r.reporterEmail && <><dt>Email</dt><dd>{r.reporterEmail}</dd></>}
              <dt>Filed</dt><dd>{formatDateTime(r.reportedAt)}</dd>
            </dl>
            {can(user, 'FILE_REPORT') && !addingSibling && (
              <div className="row">
                <button type="button" className="btn btn-small" onClick={() => setAddingSibling(true)}>Add sibling</button>
              </div>
            )}
          </div>
          {addingSibling && (
            <AddSiblingForm original={c} regionName={regionName} incidentName={incidentName}
                            onFiled={sibling => navigate(`/cases/${sibling.caseId}`)}
                            onCancel={() => setAddingSibling(false)} />
          )}
          <FamilyEmails caseId={caseId} status={c.status} hasAddress={!!r.reporterEmail} />
          <div className="stack">
            <h2 className="title-sm">History</h2>
            <ol className="timeline">
              {[...c.history].reverse().map((h, i) => (
                <li key={i}>
                  <span className="body-sm">{h.text}</span>
                  <span className="caption muted">{formatDateTime(h.at)}</span>
                </li>
              ))}
            </ol>
          </div>
        </aside>
      </div>
    </div>
  )
}

/** "About 70, female, last seen near Kashmere Gardens." */
function describe(r: ReportView): string {
  const gender = genderLabel(r.gender)
  const who = [r.age !== null ? `About ${r.age}` : 'Age unknown', gender !== 'Unknown' ? gender.toLowerCase() : null]
  return who.filter(Boolean).join(', ') + (r.lastKnownLocation ? `, last seen near ${r.lastKnownLocation}.` : '.')
}

/** What should happen to this case now, in the words of what this user is allowed to do. */
function nextStep(c: CaseResponse, user: UserView | null): string {
  switch (c.status) {
    case 'OPEN': return 'Next: run a match search against the registered survivors.'
    case 'POSSIBLE_MATCH':
      if (can(user, 'CONFIRM_MATCH')) return 'Next: compare the candidates, then confirm the right one or reject them all.'
      return c.reviewRequest ? 'Next: a coordinator decides on the requested review.'
        : 'Next: request a review of the most likely candidate.'
    case 'CONFIRMED':
      return can(user, 'MARK_REUNITED') ? 'Next: mark the case reunited once the family is together.'
        : 'Next: a coordinator marks the case reunited once the family is together.'
    case 'REUNITED': return 'This case is complete.'
  }
}

/** Where the last search looked: one line per widening step. */
function SearchSteps({ search }: { search: SearchResponse }) {
  return (
    <div className="stack" style={{ gap: 'var(--space-xs)' }}>
      <p className="body-sm">
        <strong>{search.modeLabel}</strong> found {plural(search.candidates.length, 'candidate')} in {search.scopeLabel}
        {search.widened ? ', after widening the search.' : '.'}
      </p>
      <div className="table-scroll">
        <table className="table">
          <thead><tr><th>Scope</th><th>Candidates</th><th>Best</th></tr></thead>
          <tbody>
            {search.steps.map(s => (
              <tr key={s.scope}>
                <td className="body-sm">{s.scope}</td>
                <td className="num">{s.candidates}</td>
                <td className="num">{s.candidates ? `${Math.round(s.bestScore * 100)}%` : '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

/** One candidate and its "why this score?" breakdown, one bar per matching strategy. */
function Candidate({ m, chosen, reviewRequested, actions }: {
  m: CandidateView; chosen: boolean; reviewRequested: boolean; actions: React.ReactNode
}) {
  return (
    <article className={`candidate${chosen ? ' chosen' : ''}`}>
      <div className="row" style={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
        <div className="stack" style={{ gap: 2 }}>
          <div className="row" style={{ gap: 'var(--space-xs)' }}>
            <h3 className="title-sm">{m.fullName}</h3>
            {chosen && <span className="tag">Confirmed</span>}
            {reviewRequested && <span className="tag">Review requested</span>}
          </div>
          <span className="caption muted">
            {m.recordId} · {m.age ?? '?'} · {genderLabel(m.gender)} · {m.facilityName}{m.incidentId ? ` · ${m.incidentId}` : ''}
          </span>
        </div>
        <span className="score-big" aria-label={`Score ${m.scorePercent} percent`}>{m.scorePercent}%</span>
      </div>
      <div className="breakdown">
        {Object.entries(m.breakdown).map(([name, score]) => (
          <BreakdownRow key={name} name={name} score={score} />
        ))}
      </div>
      {actions && <div className="row">{actions}</div>}
    </article>
  )
}

function BreakdownRow({ name, score }: { name: string; score: number }) {
  const pct = Math.round(score * 100)
  return (
    <>
      <span className="muted">{name}</span>
      <span className="bar" role="img" aria-label={`${name} ${pct}%`}><span style={{ width: `${pct}%` }} /></span>
      <span className="num" style={{ textAlign: 'right' }}>{pct}%</span>
    </>
  )
}
