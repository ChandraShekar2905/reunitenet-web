import { Fragment, useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { ApiError, api } from '../api/client'
import type { ActionType, AuditPageResponse } from '../api/types'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { DownloadMenu } from '../components/DownloadMenu'
import { LoadingRows } from '../components/LoadingRows'
import { PageHeader } from '../components/PageHeader'
import { usePageTitle } from '../components/usePageTitle'
import { formatDateTime, formatDay, formatTime, plural, roleLabel } from '../format'

const TYPES: { value: ActionType; label: string }[] = [
  { value: 'IMPORT', label: 'Imports' },
  { value: 'REPORT', label: 'Reports filed' },
  { value: 'SEARCH', label: 'Searches' },
  { value: 'REVIEW', label: 'Review requests' },
  { value: 'DECISION', label: 'Decisions' },
  { value: 'EXPORT', label: 'Downloads' },
  { value: 'USER', label: 'User changes' },
]

/** Who did what and when. The menu hides this page from volunteers; the backend refuses them either way. */
export function AuditPage() {
  usePageTitle('Audit trail')
  const { user } = useAuth()
  return (
    <div className="container page-body">
      <PageHeader title="Audit trail"
                  actions={can(user, 'EXPORT_REPORTS') && <DownloadMenu path="/api/audit/export" label="Download full trail" />}>
        <p className="page-lead">Every import, report, search, decision and user change, with who made it and when.</p>
      </PageHeader>
      {can(user, 'VIEW_AUDIT') ? <AuditTable />
        : <p className="notice">The audit trail is not available for your role. Coordinators and administrators can read it.</p>}
    </div>
  )
}

function AuditTable() {
  // The page and the filters live in the address (?type=IMPORT&page=2), so refresh, Back and shared links all keep the place.
  const [params, setParams] = useSearchParams()
  const page = Math.max(1, Math.floor(Number(params.get('page'))) || 1)
  const username = params.get('user') ?? ''
  const type = TYPES.find(t => t.value === params.get('type'))?.value ?? ''
  const filtered = username !== '' || type !== ''
  const [data, setData] = useState<AuditPageResponse | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let current = true                          // clicking fast: an older, slower answer must not replace a newer one
    const query = new URLSearchParams({ page: String(page - 1) })      // the backend counts pages from 0
    if (username) query.set('username', username)
    if (type) query.set('type', type)
    api<AuditPageResponse>(`/api/audit?${query}`)
      .then(d => { if (current) { setData(d); setError(null) } })
      .catch((e: unknown) => { if (current) setError(e instanceof ApiError ? e.message : 'Could not load the audit trail.') })
    return () => { current = false }
  }, [page, username, type])

  const change = (key: 'page' | 'user' | 'type', value: string) => setParams(prev => {
    const next = new URLSearchParams(prev)
    if (key !== 'page') next.delete('page')      // another filter starts at its first page
    if (value) next.set(key, value)
    else next.delete(key)
    return next
  })
  const go = (to: number) => {
    change('page', to === 1 ? '' : String(to))
    window.scrollTo(0, 0)      // the buttons are under the table; the next page is read from its top
  }
  // Someone named in the address but not in the trail still shows as chosen, instead of an empty box.
  const people = [...new Set([...(data?.usernames ?? []), ...(username ? [username] : [])])]

  return (
    <section>
      <div className="section-head">
        <div className="row">
          <h2 className="heading-sm">Actions</h2>
          {data && <span className="label-mono muted">{plural(data.total, 'action')}</span>}
        </div>
        <div className="filters">
          <select className="input" aria-label="Person" value={username} onChange={e => change('user', e.target.value)}>
            <option value="">Everyone</option>
            {people.map(u => <option key={u} value={u}>{u}</option>)}
          </select>
          <select className="input" aria-label="Kind of action" value={type} onChange={e => change('type', e.target.value)}>
            <option value="">All actions</option>
            {TYPES.map(t => <option key={t.value} value={t.value}>{t.label}</option>)}
          </select>
        </div>
      </div>

      {error && <p className="notice notice-error" role="alert" style={{ marginTop: 'var(--space-md)' }}>{error}</p>}
      {!data && !error && <LoadingRows label="Loading the audit trail" rows={8} />}
      {data?.entries.length === 0 && (
        <div className="empty stack">
          <p className="lead-serif muted">
            {data.total > 0 ? 'There is nothing on this page.' : filtered ? 'No actions match these filters.' : 'Nothing recorded yet.'}
          </p>
          {filtered && <div><button type="button" className="btn btn-small" onClick={() => setParams({})}>Clear filters</button></div>}
        </div>
      )}
      {data && data.entries.length > 0 && (
        <table className="table stacked">
          <thead><tr><th>Time</th><th>User</th><th>Role</th><th>Action</th><th>Case</th></tr></thead>
          <tbody>
            {data.entries.map((e, i) => {
              const day = formatDay(e.at)
              return (
                <Fragment key={e.id}>
                  {(i === 0 || day !== formatDay(data.entries[i - 1].at)) && (
                    <tr className="day-row"><th colSpan={5} scope="colgroup">{day}</th></tr>
                  )}
                  <tr>
                    <td className="caption" style={{ whiteSpace: 'nowrap' }} title={formatDateTime(e.at)}>{formatTime(e.at)}</td>
                    <td className="body-sm">{e.username}</td>
                    <td className="caption">{roleLabel(e.role)}</td>
                    <td className="body-sm main">{e.description}</td>
                    <td className="num" style={{ whiteSpace: 'nowrap' }}>{e.caseId && <Link to={`/cases/${e.caseId}`}>{e.caseId}</Link>}</td>
                  </tr>
                </Fragment>
              )
            })}
          </tbody>
        </table>
      )}
      {data && (data.totalPages > 1 || page > 1) && (
        <div className="row pager">
          <button type="button" className="btn btn-small" disabled={page <= 1} onClick={() => go(page - 1)}>Newer</button>
          <span className="caption muted">Page {page} of {Math.max(1, data.totalPages)}</span>
          <button type="button" className="btn btn-small" disabled={page >= data.totalPages} onClick={() => go(page + 1)}>Older</button>
        </div>
      )}
    </section>
  )
}
