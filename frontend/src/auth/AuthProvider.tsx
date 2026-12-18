import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, setApiToken, setUnauthorizedHandler } from '../api/client'
import type { LoginResponse, Role, UserView } from '../api/types'
import { AuthContext } from './authContext'

const STORAGE_KEY = 'reunitenet.session'

interface Session {
  token: string
  expiresAt: string
  user: UserView
}

/** sessionStorage: survives a page refresh, cleared when the tab closes. Expired sessions are dropped. */
function loadSession(): Session | null {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    const s = raw ? (JSON.parse(raw) as Session) : null
    const valid = s && new Date(s.expiresAt).getTime() > Date.now() ? s : null
    setApiToken(valid?.token ?? null)
    return valid
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(loadSession)

  const logout = useCallback(() => {
    sessionStorage.removeItem(STORAGE_KEY)
    setApiToken(null)
    setSession(null)
  }, [])

  // Any 401 (e.g. an expired or revoked token) signs the user out.
  useEffect(() => setUnauthorizedHandler(logout), [logout])

  // Sign out when the token expires, even if no request is made.
  useEffect(() => {
    if (!session) return
    const timer = setTimeout(logout, new Date(session.expiresAt).getTime() - Date.now())
    return () => clearTimeout(timer)
  }, [session, logout])

  const login = useCallback(async (username: string, password: string, role: Role) => {
    const res = await api<LoginResponse>('/api/auth/login', {
      method: 'POST',
      body: { username, password, role },
      skipAuthHandling: true,
    })
    const s: Session = { token: res.token, expiresAt: res.expiresAt, user: res.user }
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(s))
    setApiToken(s.token)
    setSession(s)
  }, [])

  const value = useMemo(() => ({ user: session?.user ?? null, login, logout }), [session, login, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
