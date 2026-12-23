import { useState, type FormEvent } from 'react'
import { ApiError, api } from '../api/client'
import type { AlertView, ImportResult } from '../api/types'
import { AlertList } from '../components/AlertList'
import { plural } from '../format'

const FORMAT_LABEL = { CSV: 'CSV', XML: 'XML', LEGACY_TXT: 'Legacy text feed' } as const

/** Alerts are extra information here: if they can't be loaded, the import itself still counts. */
const loadAlerts = () => api<AlertView[]>('/api/alerts').catch(() => null)

/** Upload a facility export; the backend picks the adapter from the file's extension. */
export function ImportPage() {
  const [file, setFile] = useState<File | null>(null)
  const [results, setResults] = useState<ImportResult[]>([])
  const [newAlerts, setNewAlerts] = useState<AlertView[]>([])
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!file) return
    setBusy(true)
    setError(null)
    const body = new FormData()
    body.append('file', file)
    try {
      const before = await loadAlerts()
      const result = await api<ImportResult>('/api/imports', { method: 'POST', body })
      setResults(rs => [result, ...rs])
      setFile(null)
      ;(e.target as HTMLFormElement).reset()
      // The backend re-matches before it answers, so this import's alerts already exist: those newer than before.
      const after = await loadAlerts()
      if (before && after) {
        const lastSeen = before[0]?.id ?? 0
        setNewAlerts(as => [...after.filter(a => a.id > lastSeen), ...as])
      }
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Import failed.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="container page-body">
      <h1 className="statement" style={{ maxWidth: 900 }}>
        <span className="lead">Import a facility list. </span>
        <span className="rest">Shelters, hospitals and relief camps each send their own format. Upload a CSV, XML or
          legacy text feed and ReuniteNet adds every survivor it hasn't seen before.</span>
      </h1>

      <form onSubmit={submit} className="card stack" style={{ maxWidth: 560 }}>
        <div className="field">
          <label htmlFor="file">Facility export <span className="hint">.csv, .xml or .txt, up to 5 MB</span></label>
          <input id="file" type="file" accept=".csv,.xml,.txt" required
                 onChange={e => setFile(e.target.files?.[0] ?? null)} />
        </div>
        {error && <p className="notice notice-error" role="alert">{error}</p>}
        <div>
          <button type="submit" className="btn btn-primary" disabled={busy || !file}>{busy ? 'Importing…' : 'Import file'}</button>
        </div>
      </form>

      {newAlerts.length > 0 && (
        <section role="status">
          <div className="section-head">
            <div className="row">
              <h2 className="heading-sm">New possible matches</h2>
              <span className="label-mono muted">{plural(newAlerts.length, 'alert')}</span>
            </div>
          </div>
          <AlertList alerts={newAlerts} />
        </section>
      )}

      {results.length > 0 && (
        <section>
          <div className="section-head"><h2 className="heading-sm">This session</h2></div>
          <div className="table-scroll">
            <table className="table">
              <thead><tr><th>File</th><th>Format</th><th>Facility</th><th>Added</th><th>Duplicates</th><th>Dataset</th></tr></thead>
              <tbody>
                {results.map((r, i) => (
                  <tr key={i}>
                    <td className="body-sm">{r.fileName}</td>
                    <td className="caption">{FORMAT_LABEL[r.format]}</td>
                    <td className="body-sm">{r.sourceName}</td>
                    <td className="num">{r.recordsAdded} / {r.recordsRead}</td>
                    <td className="num">{r.duplicatesSkipped}</td>
                    <td className="num">{r.datasetId ?? 'nothing new'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="caption muted" style={{ marginTop: 'var(--space-sm)' }}>
            {plural(results.reduce((n, r) => n + r.recordsAdded, 0), 'survivor')} added.
          </p>
        </section>
      )}
    </div>
  )
}
