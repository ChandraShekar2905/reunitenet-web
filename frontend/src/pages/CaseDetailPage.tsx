import { useCallback, useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { ApiError, api } from '../api/client'
import type { CandidateView, CaseResponse, ReferenceData, ReportView, SearchMode, SearchResponse, UserView } from '../api/types'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { AddSiblingForm } from '../components/AddSiblingForm'
import { Candidate } from '../components/Candidate'
import { CaseProgress } from '../components/CaseProgress'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { DownloadMenu } from '../components/DownloadMenu'
import { FamilyEmails } from '../components/FamilyEmails'
import { LoadingRows } from '../components/LoadingRows'
import { PageHeader } from '../components/PageHeader'
import { PersonFigure } from '../components/PersonFigure'
import { Segmented } from '../components/Segmented'
import { StatusMarker } from '../components/StatusMarker'
import { useToast } from '../components/toastContext'
import { usePageTitle } from '../components/usePageTitle'
import { formatDateTime, genderLabel, plural } from '../format'

const MODES: { value: SearchMode; label: string }[] = [
  { value: 'STANDARD', label: 'Standard' },
  { value: 'CHILD_PRIORITY', label: 'Child priority' },
]

/** An action waiting for a yes in the dialog. */
type Pending = { kind: 'confirm'; candidate: CandidateView } | { kind: 'reject' } | { kind: 'reunite' }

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
  const toast = useToast()
  const [c, setCase] = useState<CaseResponse | null>(null)
  const [reference, setReference] = useState<ReferenceData | null>(null)
  const [search, setSearch] = useState<SearchResponse | null>(null)
  const [mode, setMode] = useState<SearchMode | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [searching, setSearching] = useState(false)
  const [pending, setPending] = useState<Pending | null>(null)
  const [addingSibling, setAddingSibling] = useState(false)
  usePageTitle(c ? `${c.report.fullName} · ${caseId}` : caseId)

  useEffect(() => {
    api<CaseResponse>(`/api/cases/${caseId}`)
      .then(setCase)
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'Could not load the case.'))
    api<ReferenceData>('/api/reference').then(setReference).catch(() => {})
  }, [caseId])

  /** Runs one action, then shows the case as the server now has it. A failed action leaves its dialog open. */
  const act = useCallback(async (action: () => Promise<unknown>, done?: string) => {
    setBusy(true)
    setError(null)
    try {
      await action()
      setCase(await api<CaseResponse>(`/api/cases/${caseId}`))
      setPending(null)
      if (done) toast(done)
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.')
    } finally {
      setBusy(false)
    }
  }, [caseId, toast])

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

  const incidentNameOf = (id: string | null) => reference?.incidents.find(x => x.incidentId === id)?.name ?? id
  const incidentName = incidentNameOf(r.incidentId)

  // The candidate to decide on: the one a volunteer asked about, otherwise the best score. It gets the black button.
  const mainCandidate = c.reviewRequest?.recordId ?? c.candidates[0]?.recordId
  const reviewed = c.candidates.find(m => m.recordId === c.reviewRequest?.recordId)
  const isOpen = (m: CandidateView, i: number) => c.confirmedRecordId
    ? m.recordId === c.confirmedRecordId
    : i === 0 || m.recordId === c.reviewRequest?.recordId

  const runSearch = async () => {
    setSearching(true)
    await act(async () => {
      setSearch(await api<SearchResponse>('/api/matches/search', { method: 'POST', body: { caseId, mode: chosenMode } }))
    })
    setSearching(false)
  }
  const post = (path: string, done: string, body?: unknown) => () =>
    act(() => api(`/api/cases/${caseId}/${path}`, { method: 'POST', body }), done)
  const ask = (action: Pending) => () => { setError(null); setPending(action) }
  const closeDialog = () => { setError(null); setPending(null) }
  const dialog = { busy, error, onCancel: closeDialog }

  return (
    <div className="container page-body">
      <PageHeader back={backLink}
                  figure={<PersonFigure age={r.age} large />}
                  title={<>{r.fullName} <StatusMarker status={c.status} label={c.statusLabel} />{c.priority && <span className="tag">Priority</span>}</>}
                  actions={
                    <>
                      {can(user, 'EXPORT_REPORTS') && <DownloadMenu path={`/api/cases/${caseId}/export`} label="Download" />}
                      {c.status === 'CONFIRMED' && can(user, 'MARK_REUNITED') && (
                        <button type="button" className="btn btn-primary" disabled={busy} onClick={ask({ kind: 'reunite' })}>Mark reunited</button>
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

      {error && !pending && <p className="notice notice-error" role="alert">{error}</p>}

      {c.reviewRequest && (
        <p className="notice">
          <strong>{c.reviewRequest.requestedBy}</strong> asked for a review of <strong>{reviewed?.fullName ?? c.reviewRequest.recordId}</strong>
          {' '}({Math.round(c.reviewRequest.score * 100)}%) on {formatDateTime(c.reviewRequest.requestedAt)}.
        </p>
      )}

      <div className="detail-grid">
        {/* ------------------------------------------------ candidates and search */}
        <section className="stack candidates">
          <div className="section-head">
            <div className="row">
              <h2 className="heading-sm">Candidates</h2>
              <span className="label-mono muted">{plural(c.candidates.length, 'match', 'matches')}</span>
            </div>
            {possible && can(user, 'REJECT_MATCH') && (
              <button type="button" className="btn btn-small" disabled={busy} onClick={ask({ kind: 'reject' })}>Reject all</button>
            )}
          </div>

          {canSearch && (
            <div className="card stack" style={{ padding: 'var(--space-lg)' }}>
              <div className="row" style={{ justifyContent: 'space-between' }}>
                <Segmented name="search-mode" label="Search mode" options={MODES} value={chosenMode} onChange={setMode} />
                <button type="button" className={`btn ${possible ? 'btn-secondary' : 'btn-primary'}`} disabled={busy} onClick={runSearch}>
                  {searching ? 'Searching…' : c.candidates.length ? 'Search again' : 'Run match search'}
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
          {c.candidates.map((m, i) => (
            <Candidate key={m.recordId} m={m} report={r} incidentName={incidentNameOf} open={isOpen(m, i)}
                       chosen={m.recordId === c.confirmedRecordId}
                       reviewRequested={m.recordId === c.reviewRequest?.recordId}
                       actions={possible && (
                         <>
                           {can(user, 'CONFIRM_MATCH') && (
                             <button type="button" className={actionClass(m.recordId === mainCandidate)} disabled={busy}
                                     onClick={ask({ kind: 'confirm', candidate: m })}>Confirm match</button>
                           )}
                           {can(user, 'REQUEST_REVIEW') && m.recordId !== c.reviewRequest?.recordId && (
                             <button type="button" className={actionClass(m.recordId === mainCandidate && !can(user, 'CONFIRM_MATCH'))} disabled={busy}
                                     onClick={post('review-request', 'Review requested. A coordinator will decide.', { recordId: m.recordId })}>Request review</button>
                           )}
                         </>
                       )} />
          ))}
        </section>

        {/* ------------------------------------------------ report and history */}
        <aside className="stack case-side">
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
                            onFiled={sibling => { toast(`Report filed as ${sibling.caseId}.`); navigate(`/cases/${sibling.caseId}`) }}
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

      {pending?.kind === 'confirm' && (
        <ConfirmDialog {...dialog} title="Confirm this match?" confirmLabel="Confirm match"
                       onConfirm={post('confirm', `Match confirmed for ${r.fullName}.`, { recordId: pending.candidate.recordId })}>
          <p><strong>{r.fullName}</strong> will be matched with <strong>{pending.candidate.fullName}</strong> at{' '}
            {pending.candidate.facilityName} ({pending.candidate.scorePercent}%).</p>
          <p className="body-sm muted">{familyNews(r)} This cannot be undone.</p>
        </ConfirmDialog>
      )}
      {pending?.kind === 'reject' && (
        <ConfirmDialog {...dialog} title={`Reject ${plural(c.candidates.length, 'candidate')}?`} confirmLabel="Reject all"
                       onConfirm={post('reject', 'Candidates rejected. The case is open again.')}>
          <p>The list is cleared and the case goes back to Open.</p>
          <p className="body-sm muted">You can search again later, but the same people may come up.</p>
        </ConfirmDialog>
      )}
      {pending?.kind === 'reunite' && (
        <ConfirmDialog {...dialog} title={`Mark ${r.fullName} reunited?`} confirmLabel="Mark reunited" 
                       onConfirm={post('reunite', `${r.fullName} is reunited. The case is closed.`)}>
          <p>Do this once the family is together. It closes the case.</p>
          <p className="body-sm muted">{familyNews(r)} This cannot be undone.</p>
        </ConfirmDialog>
      )}
    </div>
  )
}

const actionClass = (main: boolean) => `btn ${main ? 'btn-primary' : 'btn-small'}`

/** What a confirmed or closed case means for the family, said before the decision is made. */
function familyNews(r: ReportView): string {
  return r.reporterEmail ? `An email to ${r.reporterName} will be queued.`
    : `${r.reporterName} gave no email address, so no email will be written.`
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
