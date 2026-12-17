import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { Field } from '../../components/ui/Field'
import { PasswordField } from '../../components/ui/PasswordField'
import { useToast } from '../../components/ui/toast-context'
import { showFormError } from '../../lib/form-errors'
import type { LoginInput } from './auth-api'
import { useAuth } from './auth-context'
import { AuthLayout } from './AuthLayout'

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
    <AuthLayout title="Sign in" subtitle="Welcome back. Your clinic's queue is waiting.">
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
        New clinic? <Link to="/signup">Create your clinic</Link>
      </p>
      <p className="mt-2 text-sm text-hint">Staff join through the invitation link their clinic admin sends.</p>
    </AuthLayout>
  )
}