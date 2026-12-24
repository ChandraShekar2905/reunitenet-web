import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { ApiError, api } from '../api/client'
import type { CaseResponse, FileReportRequest, ReferenceData } from '../api/types'
import { PageHeader } from '../components/PageHeader'
import { useToast } from '../components/toastContext'
import { usePageTitle } from '../components/usePageTitle'

const EMPTY = {
  fullName: '', age: '', gender: '', lastKnownLocation: '', description: '', lastSeenRegionId: '', incidentId: '',
  reporterName: '', reporterPhone: '', reporterEmail: '', relationship: '',
}
type Form = typeof EMPTY

/** Turns the form's strings into the request: blanks are left out, age becomes a number. */
function toRequest(f: Form): FileReportRequest {
  const opt = (v: string) => (v.trim() === '' ? undefined : v.trim())
  return {
    fullName: f.fullName.trim(), reporterName: f.reporterName.trim(),
    age: f.age === '' ? undefined : Number(f.age), gender: opt(f.gender),
    lastKnownLocation: opt(f.lastKnownLocation), description: opt(f.description),
    lastSeenRegionId: opt(f.lastSeenRegionId), incidentId: opt(f.incidentId),
    reporterPhone: opt(f.reporterPhone), reporterEmail: opt(f.reporterEmail), relationship: opt(f.relationship),
  }
}

/** A family member reports someone missing; filing opens a case and goes straight to it. */
export function NewReportPage() {
  usePageTitle('File a report')
  const navigate = useNavigate()
  const toast = useToast()
  const [form, setForm] = useState<Form>(EMPTY)
  const [reference, setReference] = useState<ReferenceData | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api<ReferenceData>('/api/reference').then(setReference).catch(() => setReference({ regions: [], incidents: [] }))
  }, [])

  const set = (key: keyof Form) =>
    (e: { target: { value: string } }) => setForm(f => ({ ...f, [key]: e.target.value }))

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const created = await api<CaseResponse>('/api/reports', { method: 'POST', body: toRequest(form) })
      toast(`Report filed as ${created.caseId}.`)
      navigate(`/cases/${created.caseId}`)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not file the report.')
      setBusy(false)
    }
  }

  return (
    <div className="container page-body">
      <PageHeader title="File a missing-person report" back={<Link to="/" className="back-link">← All cases</Link>}>
        <p className="page-lead">Only the two names are required. Every other detail helps find the right person.</p>
      </PageHeader>

      <form onSubmit={submit}>
        <section className="form-section">
          <div>
            <h2 className="title-sm">Missing person</h2>
            <p className="body-sm muted">Estimates and uncertain spellings are fine. The search allows for both.</p>
          </div>
          <div className="form-grid">
            <div className="field span-2">
              <label htmlFor="fullName">Full name</label>
              <input id="fullName" className="input" required maxLength={200} value={form.fullName} onChange={set('fullName')} />
            </div>
            <div className="field">
              <label htmlFor="age">Approximate age <span className="hint">optional</span></label>
              <input id="age" className="input" type="number" min={0} max={130} value={form.age} onChange={set('age')} />
            </div>
            <div className="field">
              <label htmlFor="gender">Gender <span className="hint">optional</span></label>
              <select id="gender" className="input" value={form.gender} onChange={set('gender')}>
                <option value="">Unknown</option>
                <option value="F">Female</option>
                <option value="M">Male</option>
              </select>
            </div>
            <div className="field">
              <label htmlFor="region">Last seen region <span className="hint">optional</span></label>
              <select id="region" className="input" value={form.lastSeenRegionId} onChange={set('lastSeenRegionId')}>
                <option value="">Not sure</option>
                {reference?.regions.map(r => <option key={r.regionId} value={r.regionId}>{r.name}, {r.state}</option>)}
              </select>
            </div>
            <div className="field">
              <label htmlFor="incident">Incident <span className="hint">optional</span></label>
              <select id="incident" className="input" value={form.incidentId} onChange={set('incidentId')}>
                <option value="">Not sure</option>
                {reference?.incidents.map(i => <option key={i.incidentId} value={i.incidentId}>{i.name}</option>)}
              </select>
            </div>
            <div className="field span-2">
              <label htmlFor="location">Last known location <span className="hint">optional</span></label>
              <input id="location" className="input" maxLength={500} value={form.lastKnownLocation} onChange={set('lastKnownLocation')} />
            </div>
            <div className="field span-2">
              <label htmlFor="description">Physical description <span className="hint">optional: clothing, marks, anything distinctive</span></label>
              <textarea id="description" className="textarea" maxLength={2000} value={form.description} onChange={set('description')} />
            </div>
          </div>
        </section>

        <section className="form-section">
          <div>
            <h2 className="title-sm">Reporter</h2>
            <p className="body-sm muted">The person looking for them. If they give an email address, ReuniteNet writes to them when a match is confirmed.</p>
          </div>
          <div className="form-grid">
            <div className="field">
              <label htmlFor="reporterName">Reporter's name</label>
              <input id="reporterName" className="input" required maxLength={200} value={form.reporterName} onChange={set('reporterName')} />
            </div>
            <div className="field">
              <label htmlFor="relationship">Relationship <span className="hint">optional</span></label>
              <input id="relationship" className="input" maxLength={100} placeholder="Parent, sibling, friend…" value={form.relationship} onChange={set('relationship')} />
            </div>
            <div className="field">
              <label htmlFor="phone">Phone <span className="hint">optional</span></label>
              <input id="phone" className="input" type="tel" maxLength={50} value={form.reporterPhone} onChange={set('reporterPhone')} />
            </div>
            <div className="field">
              <label htmlFor="email">Email <span className="hint">optional</span></label>
              <input id="email" className="input" type="email" value={form.reporterEmail} onChange={set('reporterEmail')} />
            </div>
          </div>
        </section>

        <div className="form-section">
          <div className="stack form-actions">
            {error && <p className="notice notice-error" role="alert">{error}</p>}
            <div className="row">
              <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Filing…' : 'File report'}</button>
              <Link to="/" className="btn btn-secondary">Cancel</Link>
            </div>
          </div>
        </div>
      </form>
    </div>
  )
}
