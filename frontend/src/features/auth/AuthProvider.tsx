import { useEffect, useState, type ReactNode } from 'react'
import { useToast } from '../../components/ui/toast-context'
import { refreshSession, setAccessToken, setSessionExpiredHandler } from '../../lib/api'
import { acceptInvite, fetchMe, login, logout, selectClinic, signupClinic, type LoginInput, type SignupInput } from './auth-api'
import { AuthContext, type AuthStatus } from './auth-context'
import type { Me } from './types'

export function AuthProvider({ children }: { children: ReactNode }) {
  const toast = useToast()
  const [status, setStatus] = useState<AuthStatus>('loading')
  const [me, setMe] = useState<Me | null>(null)

  // On first load: the access token is gone (memory only), so try the refresh cookie.
  useEffect(() => {
    let cancelled = false

    setSessionExpiredHandler(() => {
      setMe(null)
      setStatus('signedOut')
      toast({ tone: 'warning', title: 'Your login has expired', message: 'Please sign in again.' })
    })

    async function restore() {
      if (await refreshSession()) {
        try {
          const user = await fetchMe()
          if (!cancelled) {
            setMe(user)
            setStatus('signedIn')
          }
          return
        } catch {
          // fall through to signed out
        }
      }
      if (!cancelled) setStatus('signedOut')
    }

    restore()
    return () => {
      cancelled = true
    }
  }, [toast])

  async function signIn(input: LoginInput) {
    await login(input)
    setMe(await fetchMe())
    setStatus('signedIn')
  }

  async function signUp(input: SignupInput) {
    await signupClinic(input)
    setMe(await fetchMe())
    setStatus('signedIn')
  }

  async function acceptInvitation(token: string, password: string) {
    await acceptInvite(token, password)
    setMe(await fetchMe())
    setStatus('signedIn')
  }

  async function chooseClinic(clinicId: number) {
    await selectClinic(clinicId)
    setMe(await fetchMe())
  }

  async function signOut() {
    try {
      await logout()
    } finally {
      setAccessToken(null)
      setMe(null)
      setStatus('signedOut')
    }
  }

  return (
    <AuthContext value={{ status, me, signIn, signUp, acceptInvitation, chooseClinic, signOut }}>
      {children}
    </AuthContext>
  )
}