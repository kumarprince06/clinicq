import { Button } from './components/ui/Button'
import { Field } from './components/ui/Field'

export default function App() {
  return (
    <main className="mx-auto my-16 grid max-w-md gap-4 px-4">
      <h1 className="text-3xl font-bold">Components</h1>
      <Field label="Email" type="email" placeholder="you@clinic.in" hint="We'll never share it." />
      <Field label="Phone" defaultValue="98111" error="Use the country code, like +919811122334." />
      <Button fullWidth>Sign in</Button>
      <Button variant="secondary">Cancel</Button>
      <Button variant="danger">Deactivate</Button>
      <Button loading>Saving…</Button>
    </main>
  )
}