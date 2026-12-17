import { useState } from 'react'
import { Banner } from './components/ui/Banner'
import { Button } from './components/ui/Button'
import { Field } from './components/ui/Field'
import { useToast } from './components/ui/toast-context'
import { api, ApiError } from './lib/api'

export default function App() {
  const toast = useToast()


  function ApiCheck() {
    const [result, setResult] = useState<{ ok: boolean; text: string } | null>(null);

    async function callMe() {
      try {
        const me = await api.get<{ email: string }>('/auth/me')
        setResult({ ok: true, text: `Signed in as ${me.email}` })
      } catch (e) {
        setResult({ ok: false, text: e instanceof ApiError ? `${e.status}: ${e.message}` : 'Unexpected error' })
      }
    }


      return (
    <div className="grid gap-2">
      <Button variant="secondary" onClick={callMe}>Call /auth/me</Button>
      {result && <Banner tone={result.ok ? 'success' : 'error'} title={result.text} />}
    </div>
  )
  }
}