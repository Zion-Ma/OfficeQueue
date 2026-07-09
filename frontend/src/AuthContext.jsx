import { createContext, useContext, useMemo, useState } from 'react'
import { clearAuth, getStoredUser, getToken, setAuth } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [token, setToken] = useState(getToken())
  const [user, setUser] = useState(getStoredUser())

  const value = useMemo(
    () => ({
      token,
      user,
      isAuthenticated: Boolean(token),
      loginSuccess(auth) {
        const nextUser = {
          userId: auth.userId,
          email: auth.email,
          displayName: auth.displayName,
          enrollments: auth.enrollments || [],
        }
        setAuth(auth.token, nextUser)
        setToken(auth.token)
        setUser(nextUser)
      },
      updateUser(nextUser) {
        setAuth(token, nextUser)
        setUser(nextUser)
      },
      logout() {
        clearAuth()
        setToken(null)
        setUser(null)
      },
    }),
    [token, user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
