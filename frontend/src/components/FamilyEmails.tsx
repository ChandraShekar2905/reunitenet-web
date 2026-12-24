import { useEffect, useState } from 'react'
import { ApiError, api } from '../api/client'
import type { CaseStatus, FamilyEmailView } from '../api/types'
import { formatDateTime } from '../format'

const CHECK_AGAIN_MS = 2000
const MAX_CHECKS = 5

/**
 * The emails the app wrote to this case's family. They are sent in the background, so right after a confirmation
 * one may still be waiting: then look again a few times. `status` is here so a change of status reloads the list.
 */
export function FamilyEmails({ caseId, status, hasAddress }: { caseId: string; status: CaseStatus; hasAddress: boolean }) {
  const [emails, setEmails] = useState<FamilyEmailView[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let current = true
    let timer: number | undefined
    const load = (checksLeft: number) => {
      api<FamilyEmailView[]>(`/api/cases/${caseId}/emails`)
        .then(list => {
          if (!current) return
          setEmails(list)
          setError(null)
          if (checksLeft > 0 && list.some(e => e.status === 'PENDING'))
            timer = window.setTimeout(() => load(checksLeft - 1), CHECK_AGAIN_MS)
        })
        .catch((e: unknown) => { if (current) setError(e instanceof ApiError ? e.message : 'Could not load the emails.') })
    }
    load(MAX_CHECKS)
    return () => { current = false; window.clearTimeout(timer) }      // leaving the page stops the checking
  }, [caseId, status])

  const familyShouldKnow = status === 'CONFIRMED' || status === 'REUNITED'
  const noAddress = familyShouldKnow && !hasAddress
  if (emails.length === 0 && !error && !noAddress) return null

  return (
    <section className="stack">
      <h2 className="title-sm">Emails to the family</h2>
      {error && <p className="notice notice-error" role="alert">{error}</p>}
      {noAddress && <p className="body-sm muted">The reporter gave no email address, so no email was written.</p>}
      {emails.length > 0 && (
        <ol className="timeline">
          {emails.map(e => (
            <li key={e.id}>
              <details>
                <summary className="body-sm">{e.subject}</summary>
                <p className="email-body body-sm">{e.body}</p>
              </details>
              <span className="caption muted" style={{ overflowWrap: 'anywhere' }}>To {e.recipient}</span>
              <span className="caption muted">{outcome(e)}</span>
            </li>
          ))}
        </ol>
      )}
    </section>
  )
}

function outcome(e: FamilyEmailView): string {
  if (e.status === 'PENDING') return 'Waiting to be sent'
  if (e.status === 'FAILED') return 'Could not be sent. Please contact the family another way.'
  const at = e.sentAt ? ` ${formatDateTime(e.sentAt)}` : ''
  return e.deliveredVia === 'simulated' ? `Simulated${at}, not really sent` : `Sent${at}`
}
