import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { PasswordField } from '../../components/ui/PasswordField'
import { useToast } from '../../components/ui/toast-context'
import { ApiError } from '../../lib/api'
import { showFormError } from '../../lib/form-errors'
import { useAuth } from './auth-context'
import { AuthLayout } from './AuthLayout'

type AcceptForm = { password: string; confirm: string }

export function AcceptInvitePage() {
  const token = useSearchParams()[0].get('token')
  const { acceptInvitation } = useAuth()
  const navigate = useNavigate()
  const toast = useToast()
  const [formError, setFormError] = useState<string | null>(null)
  const [linkDead, setLinkDead] = useState(false)
  const { register, handleSubmit, setError, getValues, formState: { errors, isSubmitting } } = useForm<AcceptForm>()

  if (!token || linkDead) {
    return (
      <AuthLayout title="This link has expired" subtitle="Invitation links work once, for 72 hours.">
        <Banner tone="warning" title={linkDead ? formError ?? 'This invitation link no longer works.' : 'This link is missing its invitation code.'}>
          Ask your clinic admin to resend the invitation, then use the newest email.
        </Banner>
        <p className="mt-6 text-sm text-muted">Already set your password? <Link to="/signin">Sign in</Link></p>
      </AuthLayout>
    )
  }

  async function onSubmit({ password }: AcceptForm) {
    setFormError(null)
    try {
      await acceptInvitation(token!, password)
      toast({ title: 'Welcome to ClinicQ', message: 'Your password is set.' })
      navigate('/', { replace: true })
    } catch (error) {
      const message = showFormError(error, setError)
      setFormError(message)
      // A dead link (invalid, expired or used) can't be fixed by retyping: show the "ask for a new link" screen.
      // A weak password (also 422) stays on the form.
      if (error instanceof ApiError && error.status === 422 && /invitation link/i.test(error.message)) setLinkDead(true)
    }
  }

  return (
    <AuthLayout title="Set your password" subtitle="You've been invited to join a clinic on ClinicQ. Choose a password to finish.">
      <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-4">
        {formError && <Banner title={formError} />}
        <PasswordField
          label="New password"
          autoComplete="new-password"
          hint="At least 8 characters. Avoid common passwords."
          error={errors.password?.message}
          {...register('password', {
            required: 'Choose a password.',
            minLength: { value: 8, message: 'Use at least 8 characters.' },
            maxLength: { value: 72, message: 'Use 72 characters or fewer.' },
          })}
        />
        <PasswordField
          label="Confirm password"
          autoComplete="new-password"
          error={errors.confirm?.message}
          {...register('confirm', {
            required: 'Type the password again.',
            validate: (v) => v === getValues('password') || "The two passwords don't match.",
          })}
        />
        <Button type="submit" fullWidth loading={isSubmitting}>Set password and sign in</Button>
      </form>
    </AuthLayout>
  )
}