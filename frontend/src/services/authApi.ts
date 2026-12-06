import type {
  LoginRequest,
  LoginResponse,
  UserProfile,
} from '../types/auth'

export async function login(
  credentials: LoginRequest
): Promise<LoginResponse> {
  const response = await fetch('/api/auth/login', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
    },
    body: JSON.stringify({
      email: credentials.email.trim(),
      password: credentials.password,
    }),
  })

  if (response.status === 401) {
    throw new Error('Invalid email or password.')
  }

  if (!response.ok) {
    throw new Error(`Login failed (${response.status}). Please try again.`)
  }

  return (await response.json()) as LoginResponse
}

export async function getCurrentUser(
  accessToken: string
): Promise<UserProfile> {
  const response = await fetch('/api/auth/me', {
    method: 'GET',
    headers: {
      Accept: 'application/json',
      Authorization: `Bearer ${accessToken}`,
    },
  })

  if (response.status === 401) {
    throw new Error('Your session has expired. Please sign in again.')
  }

  if (!response.ok) {
    throw new Error(`Unable to retrieve user profile (${response.status}).`)
  }

  return (await response.json()) as UserProfile
}
