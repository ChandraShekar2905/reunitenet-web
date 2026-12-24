import { useState, type FormEvent } from 'react'
import { ApiError, api } from '../api/client'
import type { AlertView, ImportResult } from '../api/types'
import { AlertList } from '../components/AlertList'
import { FileDrop } from '../components/FileDrop'
import { PageHeader } from '../components/PageHeader'
import { usePageTitle } from '../components/usePageTitle'
import { plural } from '../format'

const FORMAT_LABEL = { CSV: 'CSV', XML: 'XML', LEGACY_TXT: 'Legacy text feed' } as const

/** Alerts are extra information here: if they can't be loaded, the import itself still counts. */
const loadAlerts = () => api<AlertView[]>('/api/alerts').catch(() => null)

/** Upload a facility export; the backend picks the adapter from the file's extension. */
export function ImportPage() {
  usePageTitle('Import')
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
      <PageHeader title="Import a facility list">
        <p className="page-lead">Shelters, hospitals and relief camps each send their own format. ReuniteNet reads all
          three and adds every survivor it hasn't seen before.</p>
      </PageHeader>

      <form onSubmit={submit} className="stack" style={{ maxWidth: 720 }}>
        <FileDrop id="file" label="Choose a file or drop it here" hint="CSV, XML or legacy text (.txt), up to 5 MB"
                  extensions={['.csv', '.xml', '.txt']} maxMb={5} file={file}
                  onFile={f => { setFile(f); setError(null) }} onReject={setError} />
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
          <table className="table stacked">
            <thead><tr><th>File</th><th>Format</th><th>Facility</th><th className="right">Added</th><th className="right">Duplicates</th><th>Dataset</th></tr></thead>
            <tbody>
              {results.map((r, i) => (
                <tr key={i}>
                  <td className="body-sm main">{r.fileName}</td>
                  <td className="caption">{FORMAT_LABEL[r.format]}</td>
                  <td className="body-sm">{r.sourceName}</td>
                  <td className="num right" data-label="Added">{r.recordsAdded} / {r.recordsRead}</td>
                  <td className="num right" data-label="Duplicates">{r.duplicatesSkipped}</td>
                  <td className="num" data-label="Dataset">{r.datasetId ?? 'nothing new'}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="caption muted" style={{ marginTop: 'var(--space-sm)' }}>
            {plural(results.reduce((n, r) => n + r.recordsAdded, 0), 'survivor')} added.
          </p>
        </section>
      )}
    </div>
  )
}
