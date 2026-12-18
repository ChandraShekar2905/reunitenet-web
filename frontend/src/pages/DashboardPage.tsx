import { useEffect, useState } from 'react'
import { ApiError, api } from '../api/client'
import type { CaseSummary } from '../api/types'
import { useAuth } from '../auth/authContext'

/** Part 1: proves the signed-in round trip (GET /api/cases with the token). The full dashboard comes next. */
export function DashboardPage() {
  const { user } = useAuth()
  const [cases, setCases] = useState<CaseSummary[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api<CaseSummary[]>('/api/cases')
      .then(setCases)
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'Could not load cases.'))
  }, [])

  const firstName = user?.fullName.split(' ')[0]
  const awaiting = cases?.filter(c => c.awaitingReview).length ?? 0
  const open = cases?.filter(c => c.status === 'OPEN' || c.status === 'POSSIBLE_MATCH').length ?? 0

  return (
    <div className="container" style={{ paddingTop: 'var(--space-xxl)', display: 'grid', gap: 'var(--space-xxl)' }}>
      <h1 className="statement" style={{ maxWidth: 900 }}>
        <span className="lead">Welcome back, {firstName}. </span>
        <span className="rest">You are signed in as {user?.roleLabel.toLowerCase()}.</span>
      </h1>
      <section>
        <div className="label-mono" style={{ padding: 'var(--space-lg) 0', borderBottom: '1px solid var(--color-hairline)' }}>
          {cases === null && !error && <span className="muted">Loading…</span>}
          {cases && (
            <>
              {cases.length} <span className="muted">cases</span> · {open} <span className="muted">active</span> ·{' '}
              {awaiting} <span className="muted">awaiting review</span>
            </>
          )}
        </div>
        {error && <p className="notice notice-error" role="alert" style={{ marginTop: 'var(--space-md)' }}>{error}</p>}
      </section>
    </div>
  )
}
