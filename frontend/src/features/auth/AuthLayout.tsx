import type { ReactNode } from 'react'

type AuthLayoutProps = {
  title: string
  subtitle: string
  children: ReactNode
  /** Wider card for longer forms such as signup. */
  wide?: boolean
}

/** Brand panel on the left, the form card on the right. Used by sign in and sign up. */
export function AuthLayout({ title, subtitle, children, wide = false }: AuthLayoutProps) {
  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      <BrandPanel />
      <main className="flex items-center justify-center p-6">
        <div className={`w-full rounded-3xl bg-white p-8 shadow-sm ring-1 ring-line sm:p-10 ${wide ? 'max-w-xl' : 'max-w-md'}`}>
          <h1 className="text-3xl font-bold">{title}</h1>
          <p className="mt-1.5 mb-6 text-muted">{subtitle}</p>
          {children}
        </div>
      </main>
    </div>
  )
}

function BrandPanel() {
  return (
    <aside className="sticky top-0 hidden h-screen flex-col justify-between bg-ink p-12 text-white lg:flex">
      <div className="flex items-center gap-2.5">
        <span className="flex size-9 items-center justify-center rounded-lg bg-primary font-heading text-lg font-bold">+</span>
        <span className="font-heading text-xl font-bold">ClinicQ</span>
      </div>

      <div>
        <h2 className="text-5xl leading-tight font-bold">Every patient,<br />in order.</h2>
        <p className="mt-4 max-w-md text-lg text-on-ink">Fair booking, a live queue and fewer no-shows for small clinics.</p>
        <div className="mt-10 flex flex-wrap gap-3 font-mono">
          <Ticket label="NOW SERVING" number="A-14" highlight />
          <Ticket label="NEXT" number="A-15" />
          <Ticket label="WALK-IN" number="W-03" />
        </div>
      </div>

      <p className="text-sm text-on-ink">Made for clinics in India.</p>
    </aside>
  )
}

function Ticket({ label, number, highlight = false }: { label: string; number: string; highlight?: boolean }) {
  return (
    <div className={highlight ? 'rounded-xl bg-accent px-5 py-3 text-ink' : 'rounded-xl bg-ink-2 px-5 py-3 ring-1 ring-ink-line'}>
      <div className="text-[11px] font-bold tracking-widest opacity-80">{label}</div>
      <div className="text-2xl font-bold">{number}</div>
    </div>
  )
}