import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { ApiError, api } from '../api/client'
import type { AuditPageResponse } from '../api/types'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { DownloadButtons } from '../components/DownloadButtons'
import { formatDateTime, plural, roleLabel } from '../format'

/** Who did what and when. The menu hides this page from volunteers; the backend refuses them either way. */
export function AuditPage() {
  const { user } = useAuth()
  return (
    <div className="container page-body">
      <h1 className="statement" style={{ maxWidth: 900 }}>
        <span className="lead">Audit trail. </span>
        <span className="rest">Every import, report, search and decision, with who made it and when.</span>
      </h1>
      {can(user, 'VIEW_AUDIT') ? <AuditTable />
        : <p className="notice">The audit trail is not available for your role. Coordinators and administrators can read it.</p>}
    </div>
  )
}

function AuditTable() {
  const { user } = useAuth()
  // The page number lives in the address (?page=2), so refresh, Back and shared links all keep the place.
  const [params, setParams] = useSearchParams()
  const page = Math.max(1, Math.floor(Number(params.get('page'))) || 1)
  const [data, setData] = useState<AuditPageResponse | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let current = true                          // clicking fast: an older, slower answer must not replace a newer one
    api<AuditPageResponse>(`/api/audit?page=${page - 1}`)
      .then(d => { if (current) { setData(d); setError(null) } })
      .catch((e: unknown) => { if (current) setError(e instanceof ApiError ? e.message : 'Could not load the audit trail.') })
    return () => { current = false }
  }, [page])

  const go = (to: number) => setParams(to === 1 ? {} : { page: String(to) })

  return (
    <section>
      <div className="section-head">
        <div className="row">
          <h2 className="heading-sm">Actions</h2>
          {data && <span className="label-mono muted">{plural(data.total, 'action')}</span>}
        </div>
        {data && (data.totalPages > 1 || page > 1) && (
          <div className="row">
            <button type="button" className="btn btn-small" disabled={page <= 1} onClick={() => go(page - 1)}>Newer</button>
            <span className="caption muted">Page {page} of {Math.max(1, data.totalPages)}</span>
            <button type="button" className="btn btn-small" disabled={page >= data.totalPages} onClick={() => go(page + 1)}>Older</button>
          </div>
        )}
      </div>

      {can(user, 'EXPORT_REPORTS') && (
        <div style={{ marginTop: 'var(--space-md)' }}>
          <DownloadButtons path="/api/audit/export" label="Download audit trail" />
        </div>
      )}
      {error && <p className="notice notice-error" role="alert" style={{ marginTop: 'var(--space-md)' }}>{error}</p>}
      {!data && !error && <p className="empty muted">Loading…</p>}
      {data?.entries.length === 0 && (
        <p className="empty lead-serif muted">{data.total === 0 ? 'Nothing recorded yet.' : 'There is nothing on this page.'}</p>
      )}
      {data && data.entries.length > 0 && (
        <div className="table-scroll">
          <table className="table">
            <thead><tr><th>Time</th><th>User</th><th>Role</th><th>Action</th><th>Case</th></tr></thead>
            <tbody>
              {data.entries.map(e => (
                <tr key={e.id}>
                  <td className="caption" style={{ whiteSpace: 'nowrap' }}>{formatDateTime(e.at)}</td>
                  <td className="body-sm">{e.username}</td>
                  <td className="caption">{roleLabel(e.role)}</td>
                  <td className="body-sm" style={{ minWidth: 240 }}>{e.description}</td>
                  <td className="num" style={{ whiteSpace: 'nowrap' }}>{e.caseId ? <Link to={`/cases/${e.caseId}`}>{e.caseId}</Link> : '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
