import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { ApiError, api } from '../api/client'
import type { AlertView, ImportResult, RecentImport } from '../api/types'
import { AlertList } from '../components/AlertList'
import { FileDrop } from '../components/FileDrop'
import { LoadingRows } from '../components/LoadingRows'
import { PageHeader } from '../components/PageHeader'
import { usePageTitle } from '../components/usePageTitle'
import { formatAgo, formatDateTime, plural } from '../format'

const FORMAT_LABEL = { CSV: 'CSV', XML: 'XML', LEGACY_TXT: 'Legacy text feed' } as const

/** Served by the frontend itself (public/samples). One per format; the facilities match those on the map. */
const SAMPLES = [
  { file: 'pdx_coastal_center.csv', format: 'CSV', about: 'A shelter in Portland, 9 people' },
  { file: 'nol_crescent_city_medical.xml', format: 'XML', about: 'A hospital in New Orleans, 8 people' },
  { file: 'sea_puget_sound_camp.txt', format: 'TXT', about: 'A relief camp in Seattle, 10 people' },
]

/** Alerts are extra information here: if they can't be loaded, the import itself still counts. */
const loadAlerts = () => api<AlertView[]>('/api/alerts').catch(() => null)

/** Upload a facility export; the backend picks the adapter from the file's extension. */
export function ImportPage() {
  usePageTitle('Import')
  const [file, setFile] = useState<File | null>(null)
  const [result, setResult] = useState<ImportResult | null>(null)
  const [recent, setRecent] = useState<RecentImport[] | null>(null)
  const [recentError, setRecentError] = useState<string | null>(null)
  const [newAlerts, setNewAlerts] = useState<AlertView[]>([])
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const loadRecent = useCallback(() => api<RecentImport[]>('/api/imports')
    .then(list => { setRecent(list); setRecentError(null) })
    .catch((e: unknown) => setRecentError(e instanceof ApiError ? e.message : 'Could not load recent imports.')), [])

  useEffect(() => { void loadRecent() }, [loadRecent])

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!file) return
    setBusy(true)
    setError(null)
    setResult(null)
    const body = new FormData()
    body.append('file', file)
    try {
      const before = await loadAlerts()
      const imported = await api<ImportResult>('/api/imports', { method: 'POST', body })
      setResult(imported)
      void loadRecent()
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

      <div className="detail-grid">
        <form onSubmit={submit} className="stack">
          <FileDrop id="file" label="Choose a file or drop it here" hint="CSV, XML or legacy text (.txt), up to 5 MB"
                    extensions={['.csv', '.xml', '.txt']} maxMb={5} file={file}
                    onFile={f => { setFile(f); setError(null) }} onReject={setError} />
          {error && <p className="notice notice-error" role="alert">{error}</p>}
          {result && <p className="notice notice-ok" role="status">{summary(result)}</p>}
          <div>
            <button type="submit" className="btn btn-primary" disabled={busy || !file}>{busy ? 'Importing…' : 'Import file'}</button>
          </div>
        </form>
        <aside className="card stack samples" aria-labelledby="samples-title">
          <div>
            <h2 id="samples-title" className="title-sm">No file at hand? Try a sample</h2>
            <p className="caption muted">Download one, then import it here. The people in it are fictional.</p>
          </div>
          <ul>
            {SAMPLES.map(s => (
              <li key={s.file}>
                <span className="tag">{s.format}</span>
                <a href={`/samples/${s.file}`} download>{s.about}</a>
              </li>
            ))}
          </ul>
          <p className="caption muted">If a file adds nobody new, someone has imported it before: people already registered are skipped.</p>
        </aside>
      </div>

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

      <section>
        <div className="section-head"><h2 className="heading-sm">Recent imports</h2></div>
        {recentError && <p className="notice notice-error" role="alert" style={{ marginTop: 'var(--space-md)' }}>{recentError}</p>}
        {!recent && !recentError && <LoadingRows label="Loading recent imports" />}
        {recent?.length === 0 && <p className="empty lead-serif muted">Nothing imported yet. Try one of the sample files.</p>}
        {recent && recent.length > 0 && (
          <table className="table stacked">
            <thead><tr><th>File</th><th>Format</th><th>Facility</th><th className="right">Survivors added</th><th className="after-number">By</th><th>When</th></tr></thead>
            <tbody>
              {recent.map(r => (
                <tr key={r.datasetId}>
                  <td className="body-sm main">{r.fileName}</td>
                  <td className="caption">{FORMAT_LABEL[r.format]}</td>
                  <td className="body-sm">{r.facilityName ?? '—'}</td>
                  <td className="num right" data-label="Added">{r.recordsAdded}</td>
                  <td className="caption after-number" data-label="By">{r.importedBy ?? '—'}</td>
                  <td className="caption" title={formatDateTime(r.importedAt)}>{formatAgo(r.importedAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}

/** What the file brought, in one sentence. */
function summary(r: ImportResult): string {
  const known = r.duplicatesSkipped === 0 ? '' : ` ${r.duplicatesSkipped} of ${r.recordsRead} were already registered.`
  if (r.recordsAdded === 0) return `${r.fileName} added nobody new: everyone in it is already registered.`
  return `${plural(r.recordsAdded, 'survivor')} added from ${r.fileName} (${r.sourceName}).${known}`
}
