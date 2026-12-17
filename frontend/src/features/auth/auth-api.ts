import { api, setAccessToken } from '../../lib/api'
import type { AuthResponse } from './types'

export type LoginInput = { email: string; password: string }

export async function login(input: LoginInput): Promise<AuthResponse> {
  // A 401 here means wrong email or password, so don't try to refresh.
  const auth = await api.post<AuthResponse>('/auth/login', input, { retryOn401: false })
  setAccessToken(auth.accessToken)
  return auth
}