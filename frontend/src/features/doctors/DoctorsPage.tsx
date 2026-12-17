import { Button } from '../../components/ui/Button'
import { useAuth } from '../auth/auth-context'
import { roleLabels } from '../auth/types'

/** Placeholder until we build the real doctors screen with the app shell. */
export function DoctorsPage() {
  const { me, signOut } = useAuth()
  const clinic = me?.memberships.find((m) => m.clinicId === me.clinicId)

  return (
    <main className="mx-auto grid max-w-2xl gap-4 px-6 py-16">
      <h1 className="text-3xl font-bold">Doctors</h1>
      <p className="m-0 text-muted">
        {me?.firstName} · {me?.role && roleLabels[me.role]} at <strong className="text-text">{clinic?.clinicName}</strong>
      </p>
      <Button variant="secondary" onClick={signOut} className="justify-self-start">Sign out</Button>
    </main>
  )
}