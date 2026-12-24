import { Link, NavLink, Outlet, useLocation } from 'react-router'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { Footer } from './Footer'
import { Wordmark } from './Wordmark'

/** Header, page content and footer for every signed-in page. The menu holds places; filing a report is an action. */
export function AppShell() {
  const { user, logout } = useAuth()
  const { pathname } = useLocation()
  const inCases = pathname === '/' || pathname.startsWith('/cases/')      // a single case still belongs to "Cases"
  return (
    <div className="page">
      <header className="app-header">
        <div className="container nav-bar">
          <Wordmark />
          <nav className="nav-links" aria-label="Main">
            <Link to="/" className="nav-link" aria-current={inCases ? 'page' : undefined}>Cases</Link>
            <NavLink to="/map" className="nav-link">Map</NavLink>
            {can(user, 'IMPORT_DATA') && <NavLink to="/imports" className="nav-link">Import</NavLink>}
            {can(user, 'VIEW_AUDIT') && <NavLink to="/audit" className="nav-link">Audit</NavLink>}
          </nav>
          <div className="nav-account">
            <span className="nav-user caption muted">{user?.fullName} · {user?.roleLabel}</span>
            {can(user, 'FILE_REPORT') && pathname !== '/reports/new' && (
              <Link to="/reports/new" className="btn btn-small">File a report</Link>
            )}
            <button type="button" className="btn btn-small btn-quiet" onClick={logout}>Sign out</button>
          </div>
        </div>
      </header>
      <main className="page-main">
        <Outlet />
      </main>
      <Footer slim />
    </div>
  )
}
