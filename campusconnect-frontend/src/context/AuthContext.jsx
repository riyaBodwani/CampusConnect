/* eslint-disable react-refresh/only-export-components */
import { createContext, useState, useEffect, useCallback } from 'react'
import { setUnauthorizedHandler } from '../api/client.js'

export const AuthContext = createContext(null)

const AUTH_STORAGE_KEY = 'campusconnect_auth'

function parseJwtPayload(token) {
  if (typeof token !== 'string') return null
  const parts = token.split('.')
  if (parts.length !== 3) return null
  try {
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/')
    const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=')
    const json = atob(padded)
    const parsed = JSON.parse(json)
    return parsed && typeof parsed === 'object' ? parsed : null
  } catch {
    return null
  }
}

function isTokenUsable(token, expectedRole = null) {
  const payload = parseJwtPayload(token)
  if (!payload) return false
  if (typeof payload.exp === 'number' && Date.now() >= payload.exp * 1000) {
    return false
  }
  if (expectedRole && typeof payload.role === 'string') {
    if (payload.role.toLowerCase() !== expectedRole.toLowerCase()) {
      return false
    }
  }
  return true
}

function sanitizeUser(user) {
  if (!user || typeof user !== 'object') return null
  const safeCopy = { ...user }
  delete safeCopy.password
  delete safeCopy.token
  return safeCopy
}

function clearAllAuthStorage() {
  try {
    sessionStorage.removeItem(AUTH_STORAGE_KEY)
  } catch {
    // Ignore storage errors
  }
  try {
    localStorage.removeItem(AUTH_STORAGE_KEY)
  } catch {
    // Ignore storage errors
  }
}

function getStoredAuth() {
  // Always purge any legacy persistent localStorage tokens for browser security
  try {
    localStorage.removeItem(AUTH_STORAGE_KEY)
  } catch {
    // Ignore storage errors
  }

  try {
    const sessionData = sessionStorage.getItem(AUTH_STORAGE_KEY)
    if (sessionData) {
      const parsed = JSON.parse(sessionData)
      if (
        parsed &&
        typeof parsed === 'object' &&
        parsed.token &&
        parsed.user &&
        isTokenUsable(String(parsed.token), parsed.role || null)
      ) {
        return {
          token: String(parsed.token),
          user: sanitizeUser(parsed.user),
          role: parsed.role || null,
        }
      }
      sessionStorage.removeItem(AUTH_STORAGE_KEY)
    }
  } catch {
    clearAllAuthStorage()
  }

  return { token: null, user: null, role: null }
}

// Module-level token holder for non-React contexts (e.g., Axios interceptors)
let currentAuthToken = null

try {
  const initial = getStoredAuth()
  currentAuthToken = initial.token || null
} catch {
  currentAuthToken = null
}

/**
 * Returns the current active, non-expired authentication token.
 * Reads memory cache with safe fallback to tab-scoped sessionStorage.
 */
export function getAuthToken() {
  if (currentAuthToken) {
    if (isTokenUsable(currentAuthToken)) {
      return currentAuthToken
    }
    currentAuthToken = null
    clearAllAuthStorage()
    return null
  }
  try {
    const stored = getStoredAuth()
    if (stored?.token) {
      currentAuthToken = stored.token
      return currentAuthToken
    }
  } catch {
    // Ignore storage errors
  }
  return null
}

export function AuthProvider({ children }) {
  const [authState, setAuthState] = useState(getStoredAuth)

  const logout = useCallback(() => {
    currentAuthToken = null
    setAuthState({ token: null, user: null, role: null })
    clearAllAuthStorage()
  }, [])

  // Keep module-level token cache and Axios 401 handler synchronized with React state
  useEffect(() => {
    currentAuthToken = authState.token || null
  }, [authState.token])

  useEffect(() => {
    setUnauthorizedHandler(logout)
    return () => setUnauthorizedHandler(null)
  }, [logout])

  const login = (newTokenOrObj, newUser, newRole = null) => {
    let t = newTokenOrObj
    let u = newUser
    let r = newRole

    if (newTokenOrObj && typeof newTokenOrObj === 'object' && 'token' in newTokenOrObj && !newUser) {
      t = newTokenOrObj.token
      u = newTokenOrObj.user
      r = newTokenOrObj.role || null
    }

    // Defensive normalization in case raw backend response is supplied
    let normalizedUser = u
    if (r === 'student' && u?.student) {
      normalizedUser = u.student
    }
    normalizedUser = sanitizeUser(normalizedUser)

    const nextState = {
      token: t,
      user: normalizedUser,
      role: r,
    }

    currentAuthToken = t || null
    setAuthState(nextState)

    // Store token strictly in tab-scoped sessionStorage (never persistent localStorage)
    try {
      localStorage.removeItem(AUTH_STORAGE_KEY)
    } catch {
      // Ignore storage errors
    }
    try {
      sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextState))
    } catch {
      // Ignore storage errors in restricted environments
    }
  }

  const value = {
    token: authState.token,
    user: authState.user,
    role: authState.role,
    isAuthenticated: Boolean(authState.token),
    login,
    logout,
    getAuthToken,
  }

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  )
}

export default AuthProvider
