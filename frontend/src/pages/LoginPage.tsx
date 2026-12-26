import { useEffect, useState, type FormEvent } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router'
import { ApiError, wakeServer } from '../api/client'
import type { Role } from '../api/types'
import { useAuth } from '../auth/authContext'
import { Footer } from '../components/Footer'
import { Segmented } from '../components/Segmented'
import { usePageTitle } from '../components/usePageTitle'
import { Wordmark } from '../components/Wordmark'

const ROLES: { value: Role; label: string }[] = [
  { value: 'ADMIN', label: 'Admin' },
  { value: 'COORDINATOR', label: 'Coordinator' },
  { value: 'VOLUNTEER', label: 'Volunteer' },
]

const STEPS = [
  { title: 'Import', text: 'Shelters, hospitals and relief camps each send lists in their own format.' },
  { title: 'Match', text: 'Reports are compared by name, age, place and description, despite misspellings.' },
  { title: 'Reunite', text: 'A coordinator confirms the match, and the case is followed until the family is together.' },
]

/** The free server sleeps when idle; after this long, say so rather than look stuck. */
const SLOW_MS = 4000

/**
 * Public demo accounts, shown only when their password is set at build time (VITE_DEMO_*_PASSWORD).
 * One click signs in. The passwords live in the hosting environment, never in the code. Admin is deliberately never listed.
 */
const DEMO_ACCOUNTS = [
  { role: 'COORDINATOR' as Role, label: 'Coordinator', username: 'coordinator',
    can: 'Confirms matches, imports facility lists and reads the audit trail.',
    password: import.meta.env.VITE_DEMO_COORDINATOR_PASSWORD as string | undefined },
  { role: 'VOLUNTEER' as Role, label: 'Volunteer', username: 'volunteer',
    can: 'Files reports, searches for matches and asks for a review.',
    password: import.meta.env.VITE_DEMO_VOLUNTEER_PASSWORD as string | undefined },
].filter((a): a is typeof a & { password: string } => !!a.password)

/**
 * Sign-in with a role choice: an account can only sign in under its own role,
 * and a wrong role is answered exactly like a wrong password.
 */
export function LoginPage() {
  usePageTitle('Sign in')
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/'
  const [role, setRole] = useState<Role>('COORDINATOR')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [showPassword, setShowPassword] = useState(false)
  const [busy, setBusy] = useState(false)
  const [waking, setWaking] = useState(true)
  const [slow, setSlow] = useState(false)
  const signedIn = user !== null
  const waiting = busy || (waking && !signedIn)

  // Wake the server while the visitor is still reading. Leaving the page cancels the ping.
  useEffect(() => {
    if (signedIn) return
    const ping = new AbortController()
    void wakeServer(ping.signal).then(() => { if (!ping.signal.aborted) setWaking(false) })
    return () => ping.abort()
  }, [signedIn])

  useEffect(() => {
    if (!waiting) return
    const timer = setTimeout(() => setSlow(true), SLOW_MS)
    return () => { clearTimeout(timer); setSlow(false) }
  }, [waiting])

  if (user) return <Navigate to={from} replace />

  async function signIn(name: string, secret: string, as: Role) {
    setBusy(true)
    setError(null)
    try {
      await login(name, secret, as)
      navigate(from, { replace: true })
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Sign-in failed.')
      setPassword('')
    } finally {
      setBusy(false)
    }
  }

  function submit(e: FormEvent) {
    e.preventDefault()
    void signIn(username, password, role)
  }

  return (
    <div className="page">
      <header className="container nav-bar"><Wordmark /></header>
      <main className="page-main container login-hero">
        <div className="login-intro">
          <h1 className="statement">
            <span className="lead">Every family, found faster. </span>
            <span className="rest">One registry for people separated by disaster.</span>
          </h1>
          <ol className="steps">
            {STEPS.map((s, i) => (
              <li key={s.title}>
                <span className="label-mono muted" aria-hidden="true">0{i + 1}</span>
                <div>
                  <h2 className="title-sm">{s.title}</h2>
                  <p className="body-sm muted">{s.text}</p>
                </div>
              </li>
            ))}
          </ol>
        </div>

        <div className="card login-card">
          {DEMO_ACCOUNTS.length > 0 && (
            <section className="demo-accounts" aria-labelledby="demo-title">
              <div>
                <h2 id="demo-title" className="heading-sm">Explore the demo</h2>
                <p className="body-sm muted">One click, no password. Every record is fictional.</p>
              </div>
              {DEMO_ACCOUNTS.map((a, i) => (
                <div key={a.role} className="demo-account">
                  <button type="button" className={`btn btn-wide ${i === 0 ? 'btn-primary' : 'btn-secondary'}`} disabled={busy}
                          aria-describedby={`demo-${a.role}`} onClick={() => signIn(a.username, a.password, a.role)}>
                    Continue as {a.label}
                  </button>
                  <p id={`demo-${a.role}`} className="caption muted">{a.can}</p>
                </div>
              ))}
            </section>
          )}

          {/* Both ways of signing in report here, between the two */}
          {error && <p className="notice notice-error" role="alert">{error}</p>}
          {slow && (
            <p className="notice" role="status">
              The demo server is waking up. This can take a few minutes.
              {busy && ' You will be signed in as soon as it is ready.'}
            </p>
          )}

          <form className={`login-form${DEMO_ACCOUNTS.length > 0 ? ' rule-top' : ''}`} onSubmit={submit} aria-labelledby="signin-title">
            <h2 id="signin-title" className={DEMO_ACCOUNTS.length > 0 ? 'title-sm' : 'heading-sm'}>
              {DEMO_ACCOUNTS.length > 0 ? 'Or sign in with an account' : 'Sign in'}
            </h2>
            <Segmented name="role" label="Sign in as" options={ROLES} value={role} onChange={setRole} />
            <div className="field">
              <label htmlFor="username">Username</label>
              <input id="username" className="input" autoComplete="username" autoCapitalize="none" required
                     value={username} onChange={e => setUsername(e.target.value)} />
            </div>
            <div className="field">
              <label htmlFor="password">Password</label>
              <div className="input-group">
                <input id="password" className="input" type={showPassword ? 'text' : 'password'}
                       autoComplete="current-password" required
                       value={password} onChange={e => setPassword(e.target.value)} />
                <button type="button" className="input-action" aria-label={showPassword ? 'Hide password' : 'Show password'}
                        onClick={() => setShowPassword(v => !v)}>
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>
            <button type="submit" className={`btn btn-wide ${DEMO_ACCOUNTS.length > 0 ? 'btn-secondary' : 'btn-primary'}`} disabled={busy}>
              {busy ? 'Signing in…' : 'Sign in'}
            </button>
            <p className="caption muted">Accounts lock after 5 wrong passwords.</p>
          </form>
        </div>
      </main>
      <Footer />
    </div>
  )
}
