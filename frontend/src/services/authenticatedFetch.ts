import {
  getAccessToken,
  clearSession,
} from './authSession'

export async function authenticatedFetch(
  endpoint: string,
  options: RequestInit = {}
): Promise<Response> {
  if (!endpoint.startsWith('/api/') || endpoint.includes('\\')) {
    throw new Error('Invalid API endpoint.')
  }

  const token = getAccessToken()

  if (!token) {
    throw new Error('Please sign in to continue.')
  }

  const headers = new Headers(options.headers)

  headers.set('Accept', 'application/json')
  headers.set('Authorization', `Bearer ${token}`)

  const response = await fetch(endpoint, {
    ...options,
    headers,
    redirect: 'error',
  })

  if (response.status === 401) {
    if (getAccessToken() === token) {
      clearSession()
    }

    throw new Error(
      'Your session has expired or is invalid. Please sign in again.'
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to perform this action.'
    )
  }

  return response
}
