import { useState } from 'react'
import { useNavigate } from 'react-router'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { ApiError } from '../../lib/api'
import { useAuth } from './auth-context'
import { roleLabels } from './types'

export function SelectClinicPage() {
  const { me, chooseClinic, signOut } = useAuth()
  const navigate = useNavigate()
  const [pendingId, setPendingId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)

  async function choose(clinicId: number) {
    setError(null)
    setPendingId(clinicId)
    try {
      await chooseClinic(clinicId)
      navigate('/doctors', { replace: true })
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong. Please try again.')
      setPendingId(null)
    }
  }

  const memberships = me?.memberships ?? []

  return (
    <main className="mx-auto grid max-w-2xl gap-6 px-6 py-16">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="m-0 text-muted">Signed in as <strong className="text-text">{me?.firstName} {me?.lastName}</strong></p>
        <Button variant="secondary" onClick={signOut}>Sign out</Button>
      </div>

      <div>
        <h1 className="text-3xl font-bold">Choose a clinic</h1>
        <p className="mt-1.5 text-muted">You work at more than one clinic. Pick where you're working now.</p>
      </div>

      {error && <Banner title={error} />}

      {memberships.length === 0 ? (
        <Banner tone="info" title="You're not part of a clinic yet">
          Ask your clinic admin to invite you, or create your own clinic.
        </Banner>
      ) : (
        <ul className="m-0 grid list-none gap-3 p-0">
          {memberships.map((m) => (
            <li key={m.clinicId}>
              <button
                type="button"
                disabled={pendingId !== null}
                onClick={() => choose(m.clinicId)}
                className="flex w-full cursor-pointer items-center gap-4 rounded-2xl bg-white p-5 text-left ring-1 ring-line transition hover:ring-2 hover:ring-primary disabled:cursor-wait disabled:opacity-70"
              >
                <span className="flex size-11 items-center justify-center rounded-xl bg-accent-soft font-heading font-bold text-accent-text">
                  {m.clinicName.slice(0, 2).toUpperCase()}
                </span>
                <span className="flex-1">
                  <span className="block font-semibold">{m.clinicName}</span>
                  <span className="text-sm text-muted">{roleLabels[m.role]}</span>
                </span>
                {pendingId === m.clinicId && (
                  <span className="size-5 animate-spin rounded-full border-[2.5px] border-primary border-r-transparent" aria-label="Opening" />
                )}
              </button>
            </li>
          ))}
        </ul>
      )}
    </main>
  )
}