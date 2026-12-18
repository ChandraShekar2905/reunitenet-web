import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../auth/authContext'

/** Route guard: signed-out users go to /login, and come back here after signing in. */
export function RequireAuth() {
  const { user } = useAuth()
  const location = useLocation()
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  return <Outlet />
}
