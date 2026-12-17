import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { Field } from '../../components/ui/Field'
import { PasswordField } from '../../components/ui/PasswordField'
import { useToast } from '../../components/ui/toast-context'
import { showFormError } from '../../lib/form-errors'
import type { SignupInput } from './auth-api'
import { useAuth } from './auth-context'
import { AuthLayout } from './AuthLayout'

const required = (what: string) => ({ value: true, message: `Enter ${what}.` })
const max = (n: number) => ({ value: n, message: `Use ${n} characters or fewer.` })

export function SignUpPage() {
  const toast = useToast()
  const { signUp } = useAuth()
  const [formError, setFormError] = useState<string | null>(null)
  const { register, handleSubmit, setError, formState: { errors, isSubmitting } } = useForm<SignupInput>()

  async function onSubmit(values: SignupInput) {
    setFormError(null)
    try {
      await signUp(values)
      toast({ title: `${values.clinic.name} is ready`, message: 'Add your first doctor to start taking bookings.' })
      // PublicOnly sends us on to the clinic once we're signed in.
    } catch (error) {
      // Server field errors arrive as "clinic.name", "admin.email"…: the same paths as our form fields.
      setFormError(showFormError(error, setError))
    }
  }

  return (
    <AuthLayout wide title="Create your clinic" subtitle="Free for small clinics. You'll be its admin and can invite your staff next.">
      <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-6">
        {formError && <Banner title={formError} />}

        <fieldset className="m-0 grid gap-4 border-0 p-0">
          <legend className="mb-3 p-0 text-xs font-bold tracking-widest text-muted">YOUR CLINIC</legend>
          <Field
            label="Clinic name"
            placeholder="Sharma Clinic"
            error={errors.clinic?.name?.message}
            {...register('clinic.name', { required: required('the clinic name'), maxLength: max(120) })}
          />
          <div className="grid gap-4 sm:grid-cols-2">
            <Field
              label="Area"
              placeholder="Salt Lake"
              error={errors.clinic?.area?.message}
              {...register('clinic.area', { required: required('the area'), maxLength: max(80) })}
            />
            <Field
              label="City"
              placeholder="Kolkata"
              error={errors.clinic?.city?.message}
              {...register('clinic.city', { required: required('the city'), maxLength: max(80) })}
            />
          </div>
        </fieldset>

        <fieldset className="m-0 grid gap-4 border-0 p-0">
          <legend className="mb-3 p-0 text-xs font-bold tracking-widest text-muted">YOU, THE ADMIN</legend>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field
              label="First name"
              autoComplete="given-name"
              error={errors.admin?.firstName?.message}
              {...register('admin.firstName', { required: required('your first name'), maxLength: max(60) })}
            />
            <Field
              label="Last name"
              autoComplete="family-name"
              error={errors.admin?.lastName?.message}
              {...register('admin.lastName', { required: required('your last name'), maxLength: max(60) })}
            />
          </div>
          <Field
            label="Email"
            type="email"
            autoComplete="email"
            placeholder="you@clinic.in"
            error={errors.admin?.email?.message}
            {...register('admin.email', {
              required: required('your email'),
              maxLength: max(160),
              pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a full email address, like name@clinic.in.' },
            })}
          />
          <Field
            label="Mobile number"
            type="tel"
            autoComplete="tel"
            placeholder="+919876543210"
            hint="With the country code. Used for WhatsApp updates."
            error={errors.admin?.phone?.message}
            {...register('admin.phone', {
              required: required('your mobile number'),
              setValueAs: (v: string) => v.replace(/[\s-]/g, ''), // allow "+91 98765 43210"
              pattern: { value: /^\+[1-9][0-9]{7,14}$/, message: 'Use the country code, like +919876543210.' },
            })}
          />
          <PasswordField
            label="Password"
            autoComplete="new-password"
            hint="At least 8 characters. Avoid common passwords."
            error={errors.admin?.password?.message}
            {...register('admin.password', {
              required: required('a password'),
              minLength: { value: 8, message: 'Use at least 8 characters.' },
              maxLength: max(72),
            })}
          />
        </fieldset>

        <Button type="submit" fullWidth loading={isSubmitting}>
          {isSubmitting ? 'Creating your clinic…' : 'Create clinic'}
        </Button>
      </form>

      <p className="mt-6 text-sm text-muted">
        Already have an account? <Link to="/signin">Sign in</Link>
      </p>
    </AuthLayout>
  )
}