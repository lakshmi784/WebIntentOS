import { useState } from 'react'
import type { FormEvent } from 'react'
import { login, getCurrentUser } from '../services/authApi'
import { setSession } from '../services/authSession'
import './LoginPage.css'

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')

  async function handleLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (isLoading || !email.trim() || !password) {
      return
    }

    setIsLoading(true)
    setError('')

    try {
      const requestedAt = Date.now()

      const response = await login({
        email: email.trim(),
        password,
      })

      const user = await getCurrentUser(response.accessToken)

      if (
        !user.enabled ||
        user.userId !== response.userId ||
        user.role !== response.role
      ) {
        throw new Error('Unable to verify your account.')
      }

      setPassword('')

      setSession({
        accessToken: response.accessToken,
        expiresAt: requestedAt + response.expiresIn * 1000,
        user,
      })
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to sign in. Please try again.'
      )
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="login-shell">
      <section className="login-brand-panel">
        <div className="login-brand">
          <div className="login-brand-mark">W</div>
          <div>
            <strong>WebIntent<span>OS</span></strong>
            <small>INTELLIGENT WORKSPACE</small>
          </div>
        </div>

        <div className="login-brand-content">
          <div className="login-eyebrow">
            INTELLIGENT WORKFLOW PLATFORM
          </div>

          <h1>
            Your intent.
            <br />
            <span>Intelligent execution.</span>
          </h1>

          <p>
            Turn business objectives into structured,
            secure and controlled workflows.
          </p>

          <div className="login-features">
            {[
              'Role-based access control',
              'Intelligent workflow planning',
              'Controlled workflow execution',
              'Persistent execution history',
            ].map((feature) => (
              <div className="login-feature" key={feature}>
                <span className="login-feature-icon">+</span>
                {feature}
              </div>
            ))}
          </div>
        </div>

        <div className="login-brand-footer">
          WebIntentOS | SNH-WD-05
        </div>
      </section>

      <main className="login-form-panel">
        <div className="login-form-container">
          <div className="login-form-kicker">
            SECURE WORKSPACE
          </div>

          <h2>Welcome back</h2>

          <p className="login-subtitle">
            Sign in to access your intelligent workspace.
          </p>

          <form onSubmit={handleLogin} className="login-form">
            <div className="login-field">
              <label htmlFor="login-email">
                Email address
              </label>

              <input
                id="login-email"
                type="email"
                placeholder="Enter your email address"
                autoComplete="username"
                value={email}
                onChange={(event) => {
                  setEmail(event.target.value)
                  setError('')
                }}
                maxLength={150}
                disabled={isLoading}
                required
              />
            </div>

            <div className="login-field">
              <label htmlFor="login-password">
                Password
              </label>

              <div className="login-password-wrapper">
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Enter your password"
                  autoComplete="current-password"
                  value={password}
                  onChange={(event) => {
                    setPassword(event.target.value)
                    setError('')
                  }}
                  maxLength={72}
                  disabled={isLoading}
                  required
                />

                <button
                  type="button"
                  className="login-password-toggle"
                  aria-pressed={showPassword}
                  onClick={() => setShowPassword((value) => !value)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>

            {error && (
              <div className="login-error" role="alert">
                {error}
              </div>
            )}

            <button
              className="login-submit"
              type="submit"
              disabled={isLoading || !email.trim() || !password}
            >
              {isLoading && (
                <span className="login-spinner" aria-hidden="true" />
              )}

              {isLoading
                ? 'Verifying your account...'
                : 'Sign in to workspace'}
            </button>
          </form>

          <div className="login-security-note">
            Protected by JWT authentication
          </div>

          <div className="login-access-note">
            Authorized employees, managers and administrators only.
          </div>
        </div>
      </main>
    </div>
  )
}
