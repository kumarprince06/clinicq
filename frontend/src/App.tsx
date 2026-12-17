import { Banner } from './components/ui/Banner'
import { Button } from './components/ui/Button'
import { Field } from './components/ui/Field'
import { useToast } from './components/ui/toast-context'

export default function App() {
  const toast = useToast()

  return (
    <main className="mx-auto my-16 grid max-w-xl gap-4 px-4">
      <h1 className="text-3xl font-bold">Components</h1>

      <Banner title="Invalid email or password">Check both and try again.</Banner>
      <Banner tone="warning" title="You don't have access to change schedules">
        Ask your clinic admin to give Receptionists "Manage schedules".
      </Banner>
      <Banner tone="info" title="You're offline" action={<Button variant="secondary">Retry</Button>}>
        Your changes are still here.
      </Banner>

      <Field label="Phone" defaultValue="98111" error="Use the country code, like +919811122334." />

      <div className="flex flex-wrap gap-2">
        <Button onClick={() => toast({ title: 'Schedule saved', message: 'New slots appear for patients right away.' })}>
          Success toast
        </Button>
        <Button variant="danger" onClick={() => toast({ tone: 'error', title: "Couldn't cancel the leave", message: 'Try again in a minute.' })}>
          Error toast
        </Button>
        <Button variant="secondary" onClick={() => toast({ tone: 'warning', title: 'Leave added, 3 bookings affected' })}>
          Warning toast
        </Button>
      </div>
    </main>
  )
}