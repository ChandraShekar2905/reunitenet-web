import { useState, type FormEvent } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import type { Role } from '../api/types'
import { useAuth } from '../auth/authContext'
import { Footer } from '../components/Footer'
import { Wordmark } from '../components/Wordmark'

const ROLES: { role: Role; label: string }[] = [
  { role: 'ADMIN', label: 'Admin' },
  { role: 'COORDINATOR', label: 'Coordinator' },
  { role: 'VOLUNTEER', label: 'Volunteer' },
]

/**
 * Public demo accounts, shown only when their password is set at build time (VITE_DEMO_*_PASSWORD).
 * The passwords live in the hosting environment, never in the code. Admin is deliberately never listed.
 */
const DEMO_ACCOUNTS = [
  { role: 'COORDINATOR' as Role, label: 'Coordinator', username: 'coordinator',
    password: import.meta.env.VITE_DEMO_COORDINATOR_PASSWORD as string | undefined },
  { role: 'VOLUNTEER' as Role, label: 'Volunteer', username: 'volunteer',
    password: import.meta.env.VITE_DEMO_VOLUNTEER_PASSWORD as string | undefined },
].filter((a): a is typeof a & { password: string } => !!a.password)

/**
 * Sign-in with the legacy role tabs: an account can only sign in through its own role's tab,
 * and a wrong tab is answered exactly like a wrong password.
 */
export function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/'
  const [role, setRole] = useState<Role>('COORDINATOR')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  if (user) return <Navigate to={from} replace />

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await login(username, password, role)
      navigate(from, { replace: true })
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Sign-in failed.')
      setPassword('')
    } finally {
      setBusy(false)
    }
  }

  const roleLabel = ROLES.find(r => r.role === role)?.label

  /** Fills the form (role tab included, since an account only signs in through its own tab). */
  function fillDemo(account: (typeof DEMO_ACCOUNTS)[number]) {
    setRole(account.role)
    setUsername(account.username)
    setPassword(account.password)
    setError(null)
  }

  return (
    <div className="page">
      <header className="container nav-bar"><Wordmark /></header>
      <main className="page-main container" style={{ display: 'grid', gap: 'var(--space-xxl)', paddingTop: 'var(--space-xxl)' }}>
        <h1 className="statement" style={{ maxWidth: 900 }}>
          <span className="lead">Every family, found faster. </span>
          <span className="rest">ReuniteNet combines shelter, hospital and relief-camp lists into one registry and
            matches missing-person reports against it, even through misspellings and estimated ages.</span>
        </h1>

        <form className="card" onSubmit={submit} style={{ maxWidth: 416, display: 'grid', gap: 'var(--space-md)' }}>
          <h2 className="heading-sm">Sign in</h2>
          <div className="pill-row" role="tablist" aria-label="Sign in as">
            {ROLES.map(r => (
              <button key={r.role} type="button" role="tab" className="pill" aria-selected={role === r.role}
                      onClick={() => setRole(r.role)}>
                {r.label}
              </button>
            ))}
          </div>
          <div className="field">
            <label htmlFor="username">Username</label>
            <input id="username" className="input" autoComplete="username" required value={username}
                   onChange={e => setUsername(e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="password">Password</label>
            <input id="password" className="input" type="password" autoComplete="current-password" required
                   value={password} onChange={e => setPassword(e.target.value)} />
          </div>
          {error && <p className="notice notice-error" role="alert">{error}</p>}
          <button type="submit" className="btn btn-primary btn-wide" disabled={busy}>
            {busy ? 'Signing in…' : `Sign in as ${roleLabel}`}
          </button>
          <p className="caption muted">Accounts lock after 5 wrong passwords.</p>

          {DEMO_ACCOUNTS.length > 0 && (
            <section className="demo-accounts rule-top" aria-label="Demo accounts">
              <p className="label-mono muted">Try the demo</p>
              {DEMO_ACCOUNTS.map(a => (
                <div key={a.role} className="demo-account">
                  <div>
                    <p className="title-sm">{a.label}</p>
                    <p className="creds caption">
                      <code className="code-chip">{a.username}</code>
                      <code className="code-chip">{a.password}</code>
                    </p>
                  </div>
                  <button type="button" className="btn btn-small" onClick={() => fillDemo(a)}>Use</button>
                </div>
              ))}
            </section>
          )}
        </form>
      </main>
      <Footer />
    </div>
  )
}
