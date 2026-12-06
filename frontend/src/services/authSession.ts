import type { AuthSession } from '../types/auth'

type SessionListener = () => void

let currentSession: AuthSession | null = null

let expirationTimer: ReturnType<typeof setTimeout> | undefined

const listeners = new Set<SessionListener>()

function notifyListeners(): void {
  listeners.forEach((listener) => listener())
}

export function getSession(): AuthSession | null {
  return currentSession
}

export function subscribeSession(
  listener: SessionListener
): () => void {
  listeners.add(listener)

  return () => {
    listeners.delete(listener)
  }
}

export function clearSession(): void {
  if (expirationTimer !== undefined) {
    clearTimeout(expirationTimer)
    expirationTimer = undefined
  }

  currentSession = null
  notifyListeners()
}

export function setSession(session: AuthSession): void {
  if (expirationTimer !== undefined) {
    clearTimeout(expirationTimer)
  }

  const remainingTime = session.expiresAt - Date.now()

  if (remainingTime <= 0) {
    clearSession()
    throw new Error('Session has already expired.')
  }

  currentSession = session

  expirationTimer = setTimeout(() => {
    clearSession()
  }, remainingTime)

  notifyListeners()
}

export function getAccessToken(): string | null {
  if (!currentSession) {
    return null
  }

  if (Date.now() >= currentSession.expiresAt) {
    clearSession()
    return null
  }

  return currentSession.accessToken
}
