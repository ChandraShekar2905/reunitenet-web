import { useLayoutEffect } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigationType } from 'react-router'
import { useAuth } from '../auth/authContext'
import { can } from '../auth/permissions'
import { Footer } from './Footer'
import { Menu } from './Menu'
import { ToastProvider } from './ToastProvider'
import { useSlidingChip } from './useSlidingChip'
import { Wordmark } from './Wordmark'

/** Header, page content and footer for every signed-in page. The menu holds places; filing a report is an action. */
export function AppShell() {
  const { user, logout } = useAuth()
  const { pathname } = useLocation()
  const navigation = useNavigationType()
  const links = useSlidingChip<HTMLElement>('[aria-current="page"]')

  // A new page starts at its top. Back and forward (POP) are left to the browser, which scrolls as far as the page has loaded.
  useLayoutEffect(() => { if (navigation !== 'POP') window.scrollTo(0, 0) }, [pathname, navigation])

  const inCases = pathname === '/' || pathname.startsWith('/cases/')      // a single case still belongs to "Cases"
  // One black button per page: a case, the import page and the users page have their own main action, so there this one is oat.
  const pageHasPrimary = pathname.startsWith('/cases/') || pathname === '/imports' || pathname === '/users'
  return (
    <div className="page">
      <header className="app-header">
        <div className="container">
          <div className="nav-bar">
            <Wordmark />
            <nav ref={links} className="nav-links chip-track" aria-label="Main">
              <Link to="/" className="nav-link" aria-current={inCases ? 'page' : undefined}>Cases</Link>
              <NavLink to="/map" className="nav-link">Map</NavLink>
              {can(user, 'IMPORT_DATA') && <NavLink to="/imports" className="nav-link">Import</NavLink>}
              {can(user, 'VIEW_AUDIT') && <NavLink to="/audit" className="nav-link">Audit</NavLink>}
              {can(user, 'MANAGE_USERS') && <NavLink to="/users" className="nav-link">Users</NavLink>}
            </nav>
            <div className="nav-account">
              {can(user, 'FILE_REPORT') && pathname !== '/reports/new' && (
                <Link to="/reports/new" className={`btn nav-action ${pageHasPrimary ? 'btn-secondary' : 'btn-primary'}`}>
                  <svg className="nav-action-icon" width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
                    <path d="M7 1v12M1 7h12" stroke="currentColor" strokeWidth="1.75" strokeLinecap="round" />
                  </svg>
                  File a report
                </Link>
              )}
              {user && (
                <Menu className="avatar" label={initials(user.fullName)} ariaLabel={`Account: ${user.fullName}, ${user.roleLabel}`}>
                  <div className="menu-head">
                    <strong className="body-sm">{user.fullName}</strong>
                    <span className="caption muted">{user.roleLabel}</span>
                  </div>
                  <button type="button" className="menu-item" onClick={logout}>Sign out</button>
                </Menu>
              )}
            </div>
          </div>
        </div>
      </header>
      <main className="page-main">
        <ToastProvider><Outlet /></ToastProvider>
      </main>
      <Footer slim />
    </div>
  )
}

/** "Jordan Rivera" → "JR": the first and last name's first letters. */
function initials(name: string): string {
  const parts = name.trim().split(/\s+/)
  return [parts[0], ...(parts.length > 1 ? [parts[parts.length - 1]] : [])].map(p => [...p][0]?.toUpperCase() ?? '').join('')
}
