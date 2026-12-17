import { api, setAccessToken } from '../../lib/api'
import type { AuthResponse, Me } from './types'

export type LoginInput = { email: string; password: string }

export async function login(input: LoginInput): Promise<void> {
  // A 401 here means wrong email or password, so don't try to refresh.
  const auth = await api.post<AuthResponse>('/auth/login', input, { retryOn401: false })
  setAccessToken(auth.accessToken)
}

export async function selectClinic(clinicId: number): Promise<void> {
  const auth = await api.post<AuthResponse>('/auth/select-clinic', { clinicId })
  setAccessToken(auth.accessToken)
}

export async function logout(): Promise<void> {
  await api.post<void>('/auth/logout', undefined, { retryOn401: false })
}

export function fetchMe(): Promise<Me> {
  return api.get<Me>('/auth/me')
}