import { api, setAccessToken } from '../../lib/api'
import type { AuthResponse, Me } from './types'

export type LoginInput = { email: string; password: string }

export type SignupInput = {
  clinic: { name: string; area: string; city: string }
  admin: { firstName: string; lastName: string; email: string; phone: string; password: string }
}

/** Creates the clinic and its first admin in one call, and logs them in. */
export async function signupClinic(input: SignupInput): Promise<void> {
  const result = await api.post<{ auth: AuthResponse }>('/clinics', input, { retryOn401: false })
  setAccessToken(result.auth.accessToken)
}

export async function login(input: LoginInput): Promise<void> {
  // A 401 here means wrong email or password, so don't try to refresh.
  const auth = await api.post<AuthResponse>('/auth/login', input, { retryOn401: false })
  setAccessToken(auth.accessToken)
}

/** Sets the password from the invitation link's token and logs the person in. */
export async function acceptInvite(token: string, password: string): Promise<void> {
  const auth = await api.post<AuthResponse>('/auth/accept-invite', { token, password }, { retryOn401: false })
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