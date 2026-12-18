import { createContext, useContext } from 'react'
import type { LoginInput, SignupInput } from './auth-api'
import type { Me } from './types'

export type AuthStatus = 'loading' | 'signedOut' | 'signedIn'

export type AuthContextValue = {
  status: AuthStatus
  me: Me | null
  signIn: (input: LoginInput) => Promise<void>
  signUp: (input: SignupInput) => Promise<void>
  acceptInvitation: (token: string, password: string) => Promise<void>
  chooseClinic: (clinicId: number) => Promise<void>
  signOut: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth must be used inside <AuthProvider>')
  return auth
}

/** The clinic of the current token. Only for pages inside <RequireClinic>. */
export function useClinicId(): number {
  const { me } = useAuth()
  if (!me?.clinicId) throw new Error('useClinicId must be used inside <RequireClinic>')
  return me.clinicId
}