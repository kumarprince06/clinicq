import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { Field } from '../../components/ui/Field'
import { Modal } from '../../components/ui/Modal'
import { useToast } from '../../components/ui/toast-context'
import { cn } from '../../lib/cn'
import { showFormError } from '../../lib/form-errors'
import { useClinicId } from '../auth/auth-context'
import { roleLabels, type Role } from '../auth/types'
import { useAddStaff } from './staff-api'
import type { AddStaffInput } from './types'

const roleHints: Record<Role, string> = {
  DOCTOR: 'Own queue and schedule',
  RECEPTIONIST: 'Front desk, leaves',
  CLINIC_ADMIN: 'Everything, incl. staff',
}

export function AddStaffDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  return (
    <Modal open={open} onClose={onClose} title="Add a staff member" description="They'll get an email with a link to set their own password.">
      <AddStaffForm onDone={onClose} />
    </Modal>
  )
}

function AddStaffForm({ onDone }: { onDone: () => void }) {
  const clinicId = useClinicId()
  const toast = useToast()
  const addStaff = useAddStaff(clinicId)
  const [formError, setFormError] = useState<string | null>(null)
  const { register, control, handleSubmit, setError, formState: { errors, isSubmitting } } =
    useForm<AddStaffInput>({ defaultValues: { role: 'RECEPTIONIST' } })
  const selectedRole = useWatch({ control, name: 'role' }) // re-renders when the role changes, to highlight the chosen card

  async function onSubmit(values: AddStaffInput) {
    setFormError(null)
    try {
      const member = await addStaff.mutateAsync(values)
      toast({
        tone: 'info',
        title: member.status === 'INVITED' ? `Invitation sent to ${member.email}` : `${member.firstName} added`,
        message: member.status === 'INVITED' ? 'The link works once, for 72 hours.' : 'They already had an account and can sign in now.',
      })
      onDone()
    } catch (error) {
      setFormError(showFormError(error, setError))
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-4">
      {formError && <Banner title={formError} />}
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="First name" error={errors.firstName?.message}
          {...register('firstName', { required: 'Enter the first name.', maxLength: { value: 60, message: 'Use 60 characters or fewer.' } })} />
        <Field label="Last name" error={errors.lastName?.message}
          {...register('lastName', { required: 'Enter the last name.', maxLength: { value: 60, message: 'Use 60 characters or fewer.' } })} />
      </div>
      <Field
        label="Email"
        type="email"
        error={errors.email?.message}
        {...register('email', {
          required: 'Enter their email.',
          pattern: { value: /^\S+@\S+\.\S+$/, message: 'Enter a full email address, like name@gmail.com.' },
        })}
      />
      <Field
        label="Mobile number"
        type="tel"
        placeholder="+919876543210"
        error={errors.phone?.message}
        {...register('phone', {
          required: 'Enter their mobile number.',
          setValueAs: (v: string) => v.replace(/[\s-]/g, ''),
          pattern: { value: /^\+[1-9][0-9]{7,14}$/, message: 'Use the country code, like +919811122334.' },
        })}
      />

      <fieldset className="m-0 border-0 p-0">
        <legend className="mb-2 p-0 text-[13px] font-semibold">Role</legend>
        <div className="grid gap-2.5 sm:grid-cols-3">
          {(Object.keys(roleLabels) as Role[]).map((role) => (
            <label
              key={role}
              className={cn(
                'flex cursor-pointer flex-col gap-1 rounded-xl border p-3',
                selectedRole === role ? 'border-primary bg-primary-soft/40 ring-3 ring-primary-soft' : 'border-line-strong',
              )}
            >
              <span className="flex items-center gap-2 text-[15px] font-semibold">
                <input type="radio" value={role} className="accent-primary" {...register('role')} />
                {roleLabels[role]}
              </span>
              <span className="text-[13px] text-muted">{roleHints[role]}</span>
            </label>
          ))}
        </div>
      </fieldset>

      <div className="mt-2 flex flex-wrap items-center justify-between gap-3 border-t border-ground pt-4">
        <span className="text-[13px] text-muted">The link works once, for 72 hours.</span>
        <div className="flex gap-2">
          <Button variant="secondary" onClick={onDone}>Cancel</Button>
          <Button type="submit" loading={isSubmitting}>Send invitation</Button>
        </div>
      </div>
    </form>
  )
}