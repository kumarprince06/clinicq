import { createContext, useContext } from 'react'
import type { LoginInput } from './auth-api'
import type { Me } from './types'

export type AuthStatus = 'loading' | 'signedOut' | 'signedIn'

export type AuthContextValue = {
  status: AuthStatus
  me: Me | null
  signIn: (input: LoginInput) => Promise<void>
  chooseClinic: (clinicId: number) => Promise<void>
  signOut: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth must be used inside <AuthProvider>')
  return auth
}