import { createContext, useContext } from 'react'
import type { Role, UserView } from '../api/types'

export interface AuthState {
  user: UserView | null
  login: (username: string, password: string, role: Role) => Promise<void>
  logout: () => void
}

export const AuthContext = createContext<AuthState | null>(null)

/** The signed-in user and the login/logout actions, from any component under <AuthProvider>. */
export function useAuth(): AuthState {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
