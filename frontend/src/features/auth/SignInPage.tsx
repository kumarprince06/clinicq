import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { Field } from '../../components/ui/Field'
import { useToast } from '../../components/ui/toast-context'
import { showFormError } from '../../lib/form-errors'
import { type LoginInput } from './auth-api'
import { useAuth } from './auth-context'
import { PasswordField } from '../../components/ui/PasswordField'

export function SignInPage() {
    const toast = useToast()
    const { signIn } = useAuth()
    const [formError, setFormError] = useState<string | null>(null)
    const { register, handleSubmit, setError, formState: { errors, isSubmitting } } = useForm<LoginInput>()

    async function onSubmit(values: LoginInput) {
        setFormError(null)
        try {
            await signIn(values)
            toast({ title: 'Signed in' })
            // No navigate() here: PublicOnly sees we're signed in and sends us to "/".
        } catch (error) {
            setFormError(showFormError(error, setError))
        }
    }

    return (
        <div className="grid min-h-screen lg:grid-cols-2">
            <BrandPanel />

            <main className="flex items-center justify-center p-6">
                <div className="w-full max-w-md rounded-3xl bg-white p-8 shadow-sm ring-1 ring-line sm:p-10">
                    <h1 className="text-3xl font-bold">Sign in</h1>
                    <p className="mt-1.5 mb-6 text-muted">Welcome back. Your clinic's queue is waiting.</p>

                    <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-4">
                        {formError && <Banner title={formError} />}

                        <Field
                            label="Email"
                            type="email"
                            autoComplete="email"
                            placeholder="you@clinic.in"
                            error={errors.email?.message}
                            {...register('email', {
                                required: 'Enter your email.',
                                pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a full email address, like name@clinic.in.' },
                            })}
                        />

                        <PasswordField
                            label="Password"
                            autoComplete="current-password"
                            error={errors.password?.message}
                            {...register('password', { required: 'Enter your password.' })}
                        />

                        <Button type="submit" fullWidth loading={isSubmitting}>
                            {isSubmitting ? 'Signing in…' : 'Sign in'}
                        </Button>
                    </form>

                    <p className="mt-6 text-sm text-muted">
                        New clinic? <a href="/signup">Create your clinic</a>
                    </p>
                    <p className="mt-2 text-sm text-hint">Staff join through the invitation link their clinic admin sends.</p>
                </div>
            </main>
        </div>
    )
}

function BrandPanel() {
    return (
        <aside className="hidden flex-col justify-between bg-ink p-12 text-white lg:flex">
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