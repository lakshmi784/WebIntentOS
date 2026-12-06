
import { useEffect, useState } from 'react'

type HealthResponse = {
  application: string
  database: string
  status: string
}

type ConnectionState = 'checking' | 'connected' | 'disconnected'

function BackendStatus() {
  const [connection, setConnection] =
    useState<ConnectionState>('checking')

  useEffect(() => {
    let active = true

    async function checkHealth() {
      try {
        const response = await fetch('/api/health')

        if (!response.ok) {
          throw new Error('Backend health check failed')
        }

        const data: HealthResponse = await response.json()

        if (active) {
          setConnection(
            data.status === 'UP' && data.database === 'UP'
              ? 'connected'
              : 'disconnected'
          )
        }
      } catch {
        if (active) {
          setConnection('disconnected')
        }
      }
    }

    void checkHealth()

    return () => {
      active = false
    }
  }, [])

  const label =
    connection === 'checking'
      ? 'Checking connection'
      : connection === 'connected'
        ? 'Backend UP · Database UP'
        : 'Connection unavailable'

  return (
    <div
      className={`environment-status health-${connection}`}
      role="status"
      aria-live="polite"
    >
      <span className="status-dot" />
      {label}
    </div>
  )
}

export default BackendStatus
