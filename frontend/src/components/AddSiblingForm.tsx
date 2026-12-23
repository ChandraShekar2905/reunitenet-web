import { useState, type FormEvent } from 'react'
import { ApiError, api } from '../api/client'
import type { CaseResponse, SiblingReportRequest } from '../api/types'

/**
 * A missing brother or sister of the person in this case. Asks only for what differs;
 * the backend copies the rest from the original report and opens a new case.
 */
export function AddSiblingForm({ original, regionName, incidentName, onFiled, onCancel }: {
  original: CaseResponse
  regionName: string | null
  incidentName: string | null
  onFiled: (sibling: CaseResponse) => void
  onCancel: () => void
}) {
  const [fullName, setFullName] = useState('')
  const [age, setAge] = useState('')
  const [gender, setGender] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const r = original.report

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    const body: SiblingReportRequest = {
      fullName: fullName.trim(),
      age: age === '' ? undefined : Number(age),
      gender: gender || undefined,
      description: description.trim() || undefined,
    }
    try {
      onFiled(await api<CaseResponse>(`/api/cases/${original.caseId}/siblings`, { method: 'POST', body }))
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not file the sibling report.')
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} className="card stack" style={{ padding: 'var(--space-lg)' }} aria-labelledby="sibling-title">
      <h2 id="sibling-title" className="title-sm">Add a sibling of {r.fullName}</h2>
      <div className="field">
        <label htmlFor="siblingName">Full name</label>
        <input id="siblingName" className="input" required autoFocus maxLength={200} value={fullName}
               onChange={e => setFullName(e.target.value)} />
      </div>
      <div className="field">
        <label htmlFor="siblingAge">Approximate age</label>
        <input id="siblingAge" className="input" type="number" min={0} max={130} value={age}
               onChange={e => setAge(e.target.value)} />
      </div>
      <div className="field">
        <label htmlFor="siblingGender">Gender</label>
        <select id="siblingGender" className="input" value={gender} onChange={e => setGender(e.target.value)}>
          <option value="">Unknown</option>
          <option value="F">Female</option>
          <option value="M">Male</option>
        </select>
      </div>
      <div className="field">
        <label htmlFor="siblingDescription">Physical description</label>
        <textarea id="siblingDescription" className="textarea" maxLength={2000} value={description}
                  onChange={e => setDescription(e.target.value)} />
      </div>

      <div className="stack rule-top" style={{ gap: 'var(--space-xs)', paddingTop: 'var(--space-md)' }}>
        <p className="caption muted">Copied from {original.caseId}</p>
        <dl className="facts">
          <dt>Reporter</dt><dd>{r.reporterName}{r.relationship ? ` (${r.relationship})` : ''}</dd>
          {r.reporterPhone && <><dt>Phone</dt><dd>{r.reporterPhone}</dd></>}
          {r.reporterEmail && <><dt>Email</dt><dd>{r.reporterEmail}</dd></>}
          <dt>Last seen</dt><dd>{r.lastKnownLocation || '—'}</dd>
          <dt>Region</dt><dd>{regionName ?? '—'}</dd>
          <dt>Incident</dt><dd>{incidentName ?? '—'}</dd>
        </dl>
      </div>

      {error && <p className="notice notice-error" role="alert">{error}</p>}
      {/* Not btn-primary: the page's one primary action is the match search */}
      <div className="row">
        <button type="submit" className="btn btn-secondary" disabled={busy}>{busy ? 'Filing…' : 'File sibling report'}</button>
        <button type="button" className="btn btn-small" disabled={busy} onClick={onCancel}>Cancel</button>
      </div>
    </form>
  )
}
