import { useEffect, useState } from 'react'
import { ApiError, api } from '../api/client'
import type { DeletionImpact, ImportResult, RecentImport } from '../api/types'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { formatAgo, formatDateTime, plural, roleLabel } from '../format'
import { ConfirmDialog } from './ConfirmDialog'
import { useToast } from './toastContext'

const FORMAT_LABEL: Record<ImportResult['format'], string> = { CSV: 'CSV', XML: 'XML', LEGACY_TXT: 'Legacy text feed' }
const SHOWN = 10

type Open = { kind: 'request' | 'delete'; item: RecentImport }

/**
 * The stored imports, newest first. A coordinator can ask for one to be deleted; an administrator sees those requests
 * on top and deletes or keeps. onDeleted runs after a deletion, onChanged after anything that changes the list.
 */
export function ImportList({ imports, onChanged, onDeleted }: {
  imports: RecentImport[]
  onChanged: () => void
  onDeleted: () => void
}) {
  const { user } = useAuth()
  const toast = useToast()
  const mayDelete = can(user, 'DELETE_DATASET')
  const mayRequest = !mayDelete && can(user, 'REQUEST_DATASET_DELETION')
  const [showAll, setShowAll] = useState(false)
  const [open, setOpen] = useState<Open | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  /** Runs one action. A failed one leaves its dialog open, with the reason in it. */
  async function act(action: () => Promise<unknown>, done: string): Promise<boolean> {
    setBusy(true)
    setError(null)
    try {
      await action()
      setOpen(null)
      toast(done)
      return true
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.')
      return false
    } finally {
      setBusy(false)
      onChanged()      // after a failure too: someone else may have been faster
    }
  }
  const show = (next: Open | null) => { setError(null); setOpen(next) }
  const dialog = { busy, error, onCancel: () => show(null) }

  const requests = imports.filter(i => i.deletionRequestedAt !== null)
  const shown = showAll ? imports : imports.slice(0, SHOWN)

  return (
    <>
      {error && !open && <p className="notice notice-error" role="alert">{error}</p>}
      {mayDelete && requests.length > 0 && (
        <section>
          <div className="section-head">
            <div className="row">
              <h2 className="heading-sm">Deletion requests</h2>
              <span className="label-mono muted">{plural(requests.length, 'request')}</span>
            </div>
          </div>
          <ul className="alert-list">
            {requests.map(i => (
              <li key={i.datasetId} className="request">
                <div>
                  <p className="body-sm">
                    <strong>{i.deletionRequestedBy}</strong> ({roleLabel(i.deletionRequesterRole).toLowerCase()}) asked to
                    delete <strong>{i.fileName}</strong>{i.deletionReason ? <>: “{i.deletionReason}”</> : ', without giving a reason.'}
                  </p>
                  <p className="caption muted">{formatDateTime(i.deletionRequestedAt!)}</p>
                </div>
                <div className="row">
                  <button type="button" className="btn btn-small" disabled={busy} aria-label={`Keep ${i.fileName}`}
                          onClick={() => void act(() => api(`/api/imports/${i.datasetId}/deletion-request`, { method: 'DELETE' }), `${i.fileName} is kept.`)}>Keep</button>
                  <button type="button" className="btn btn-small" disabled={busy} aria-label={`Delete ${i.fileName}, as requested`}
                          onClick={() => show({ kind: 'delete', item: i })}>Delete</button>
                </div>
              </li>
            ))}
          </ul>
        </section>
      )}

      <section>
        <div className="section-head">
          <div className="row">
            <h2 className="heading-sm">{showAll ? 'All imports' : 'Recent imports'}</h2>
            {imports.length > SHOWN && <span className="label-mono muted">{shown.length} of {imports.length}</span>}
          </div>
          {imports.length > SHOWN && (
            <button type="button" className="btn btn-small" onClick={() => setShowAll(s => !s)}>
              {showAll ? `Show latest ${SHOWN}` : 'Show all'}
            </button>
          )}
        </div>
        {imports.length === 0 && <p className="empty lead-serif muted">Nothing imported yet. Try one of the sample files.</p>}
        {imports.length > 0 && (
          <table className="table stacked import-table">
            <thead>
              <tr><th>File</th><th>Format</th><th>Facility</th><th className="right">Survivors added</th><th className="after-number">By</th><th>When</th>
                {(mayDelete || mayRequest) && <th><span className="visually-hidden">Actions</span></th>}</tr>
            </thead>
            <tbody>
              {shown.map(i => (
                <tr key={i.datasetId}>
                  <td className="body-sm main">{i.fileName}</td>
                  <td className="caption">{FORMAT_LABEL[i.format]}</td>
                  <td className="body-sm">{i.facilityName ?? '—'}</td>
                  <td className="num right" data-label="Added">{i.recordsAdded}</td>
                  <td className="caption after-number" data-label="By">{i.importedBy ?? '—'}</td>
                  <td className="caption" title={formatDateTime(i.importedAt)}>{formatAgo(i.importedAt)}</td>
                  {(mayDelete || mayRequest) && (
                    <td className="right">
                      {mayDelete && (
                        <button type="button" className="btn btn-small" disabled={busy} aria-label={`Delete ${i.fileName}`}
                                onClick={() => show({ kind: 'delete', item: i })}>Delete</button>
                      )}
                      {mayRequest && (i.deletionRequestedAt !== null
                        ? <span className="caption muted">Deletion requested</span>
                        : <button type="button" className="btn btn-small" disabled={busy} aria-label={`Request deletion of ${i.fileName}`}
                                  onClick={() => show({ kind: 'request', item: i })}>Request deletion</button>)}
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      {open?.kind === 'request' && (
        <RequestDialog {...dialog} item={open.item}
                       onRequest={reason => void act(() => api(`/api/imports/${open.item.datasetId}/deletion-request`,
                         { method: 'POST', body: { reason } }), 'Deletion requested. An administrator will decide.')} />
      )}
      {open?.kind === 'delete' && (
        <DeleteDialog {...dialog} item={open.item}
                      onDelete={() => void act(() => api(`/api/imports/${open.item.datasetId}`, { method: 'DELETE' }),
                        `${open.item.fileName} is deleted.`).then(ok => { if (ok) onDeleted() })} />
      )}
    </>
  )
}

interface DialogProps { item: RecentImport; busy: boolean; error: string | null; onCancel: () => void }

function RequestDialog({ item, onRequest, ...dialog }: DialogProps & { onRequest: (reason: string) => void }) {
  const [reason, setReason] = useState('')
  return (
    <ConfirmDialog {...dialog} title={`Request deletion of ${item.fileName}?`} confirmLabel="Request deletion" onConfirm={() => onRequest(reason)}>
      <p>An administrator decides whether the {plural(item.recordsAdded, 'person', 'people')} added by this file are removed.</p>
      <div className="field">
        <label htmlFor="reason">Reason <span className="hint">optional</span></label>
        <textarea id="reason" className="textarea" maxLength={300} placeholder="Wrong file, outdated list…" value={reason}
                  onChange={e => setReason(e.target.value)} />
      </div>
    </ConfirmDialog>
  )
}

/** Asks the server what would change before offering to do it. */
function DeleteDialog({ item, onDelete, ...dialog }: DialogProps & { onDelete: () => void }) {
  const [impact, setImpact] = useState<DeletionImpact | null>(null)
  const [failed, setFailed] = useState<string | null>(null)

  useEffect(() => {
    api<DeletionImpact>(`/api/imports/${item.datasetId}/deletion-impact`).then(setImpact)
      .catch((e: unknown) => setFailed(e instanceof ApiError ? e.message : 'Could not check what would change.'))
  }, [item.datasetId])

  const blocked = impact !== null && impact.blockingCases.length > 0
  return (
    <ConfirmDialog {...dialog} error={dialog.error ?? failed} title={`Delete ${item.fileName}?`} confirmLabel="Delete"
                   confirmDisabled={!impact || blocked} onConfirm={onDelete}>
      {!impact && !failed && <p className="muted" role="status">Checking what would change…</p>}
      {impact && blocked && (
        <p className="notice">It cannot be deleted: the confirmed match of {impact.blockingCases.join(', ')} is in this file.</p>
      )}
      {impact && !blocked && (
        <>
          <p>{plural(impact.people, 'person leaves', 'people leave')} the registry. {caseChanges(impact)}</p>
          <p className="body-sm muted">This cannot be undone, but the file can be imported again.</p>
        </>
      )}
    </ConfirmDialog>
  )
}

function caseChanges({ changedCases: changed, reopenedCases: reopened }: DeletionImpact): string {
  if (changed.length === 0) return 'No case is affected.'
  const lose = `${changed.join(', ')} ${changed.length === 1 ? 'loses' : 'lose'} candidates.`
  return reopened.length === 0 ? lose
    : `${lose} ${reopened.join(', ')} ${reopened.length === 1 ? 'has' : 'have'} nobody left and ${reopened.length === 1 ? 'goes' : 'go'} back to Open.`
}
