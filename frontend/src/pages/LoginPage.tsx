import { useEffect, useState, type FormEvent } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import globe from '../assets/globe.svg'
import type { Role } from '../api/types'
import { useAuth } from '../auth/authContext'
import { Footer } from '../components/Footer'
import { Segmented } from '../components/Segmented'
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
    password: import.meta.env.VITE_DEMO_COORDINATOR_PASSWORD as string | undefined },
  { role: 'VOLUNTEER' as Role, label: 'Volunteer', username: 'volunteer',
    password: import.meta.env.VITE_DEMO_VOLUNTEER_PASSWORD as string | undefined },
].filter((a): a is typeof a & { password: string } => !!a.password)

/**
 * Sign-in with a role choice: an account can only sign in under its own role,
 * and a wrong role is answered exactly like a wrong password.
 */
export function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/'
  const [role, setRole] = useState<Role>('COORDINATOR')
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [showPassword, setShowPassword] = useState(false)
  const [busy, setBusy] = useState(false)
  const [slow, setSlow] = useState(false)

  useEffect(() => {
    if (!busy) return
    const timer = setTimeout(() => setSlow(true), SLOW_MS)
    return () => { clearTimeout(timer); setSlow(false) }
  }, [busy])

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
      <div className="login-stage">
        <img className="login-globe" src={globe} alt="" />      {/* decoration only, so the empty alt hides it from screen readers */}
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
            <h2 className="heading-sm">Sign in</h2>
            <form className="login-form" onSubmit={submit}>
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
              {error && <p className="notice notice-error" role="alert">{error}</p>}
              <button type="submit" className="btn btn-primary btn-wide" disabled={busy}>
                {busy ? 'Signing in…' : 'Sign in'}
              </button>
              {slow
                ? <p className="caption muted" role="status">The demo server is waking up. This can take about a minute.</p>
                : <p className="caption muted">Accounts lock after 5 wrong passwords.</p>}
            </form>

            {DEMO_ACCOUNTS.length > 0 && (
              <section className="demo-accounts rule-top" aria-label="Demo accounts">
                <p className="body-sm muted">Just looking around? No password needed.</p>
                {DEMO_ACCOUNTS.map(a => (
                  <button key={a.role} type="button" className="btn btn-secondary btn-wide" disabled={busy}
                          onClick={() => signIn(a.username, a.password, a.role)}>
                    Continue as {a.label}
                  </button>
                ))}
              </section>
            )}
          </div>
        </main>
      </div>
      <Footer />
    </div>
  )
}
