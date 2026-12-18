import { NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { Footer } from './Footer'
import { Wordmark } from './Wordmark'

/** Header, page content and footer for every signed-in page. */
export function AppShell() {
  const { user, logout } = useAuth()
  return (
    <div className="page">
      <header className="container nav-bar">
        <div style={{ display: 'flex', alignItems: 'center', gap: 'var(--space-lg)' }}>
          <Wordmark />
          <nav className="pill-row" aria-label="Main">
            <NavLink to="/" end className="pill">Cases</NavLink>
            <NavLink to="/map" className="pill">Map</NavLink>
            {can(user, 'FILE_REPORT') && <NavLink to="/reports/new" className="pill">File report</NavLink>}
            {can(user, 'IMPORT_DATA') && <NavLink to="/imports" className="pill">Import</NavLink>}
          </nav>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 'var(--space-sm)' }}>
          <span className="caption muted">{user?.fullName} · {user?.roleLabel}</span>
          <button type="button" className="btn-small btn" onClick={logout}>Sign out</button>
        </div>
      </header>
      <main className="page-main">
        <Outlet />
      </main>
      <Footer />
    </div>
  )
}
