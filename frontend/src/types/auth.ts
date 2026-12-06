export type UserRole = 'EMPLOYEE' | 'MANAGER' | 'ADMIN'

export interface LoginRequest {
  email: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  userId: number
  fullName: string
  email: string
  role: UserRole
}

export interface UserProfile {
  userId: number
  fullName: string
  email: string
  role: UserRole
  enabled: boolean
}

export interface AuthSession {
  accessToken: string
  expiresAt: number
  user: UserProfile
}
