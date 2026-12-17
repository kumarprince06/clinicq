import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { Field } from '../../components/ui/Field'
import { Modal } from '../../components/ui/Modal'
import { SelectField } from '../../components/ui/SelectField'
import { useToast } from '../../components/ui/toast-context'
import { showFormError } from '../../lib/form-errors'
import { useClinicId } from '../auth/auth-context'
import { useCreateDoctor, useSpecialties } from './doctors-api'
import type { CreateDoctorInput } from './types'

type AddDoctorDialogProps = { open: boolean; onClose: () => void }

export function AddDoctorDialog({ open, onClose }: AddDoctorDialogProps) {
    return (
        <Modal open={open} onClose={onClose} title="Add a doctor" description="You can set their weekly hours right after.">
            {/* The form mounts fresh each time the dialog opens, so old values and errors are gone */}
            <AddDoctorForm onDone={onClose} />
        </Modal>
    )
}

function AddDoctorForm({ onDone }: { onDone: () => void }) {
    const clinicId = useClinicId()
    const toast = useToast()
    const specialties = useSpecialties()
    const createDoctor = useCreateDoctor(clinicId)
    const [formError, setFormError] = useState<string | null>(null)
    const { register, handleSubmit, setError, formState: { errors, isSubmitting } } = useForm<CreateDoctorInput>()

    async function onSubmit(values: CreateDoctorInput) {
        setFormError(null)
        try {
            const doctor = await createDoctor.mutateAsync(values)
            toast({ title: `Dr. ${doctor.firstName} ${doctor.lastName} added`, message: 'Set a weekly schedule so patients can book.' })
            onDone()
        } catch (error) {
            setFormError(showFormError(error, setError))
        }
    }

    return (
        <form noValidate onSubmit={handleSubmit(onSubmit)} className="grid gap-4">
            {formError && <Banner title={formError} />}

            <div className="grid gap-4 sm:grid-cols-2">
                <Field
                    label="First name"
                    autoComplete="off"
                    error={errors.firstName?.message}
                    {...register('firstName', {
                        required: 'Enter the first name.',
                        maxLength: { value: 60, message: 'Use 60 characters or fewer.' },
                    })}
                />
                <Field
                    label="Last name"
                    autoComplete="off"
                    error={errors.lastName?.message}
                    {...register('lastName', {
                        required: 'Enter the last name.',
                        maxLength: { value: 60, message: 'Use 60 characters or fewer.' },
                    })}
                />
            </div>

            <SelectField
                label="Specialty"
                defaultValue=""
                disabled={specialties.isPending}
                error={errors.specialty?.message ?? (specialties.isError ? "Couldn't load specialties. Close and try again." : undefined)}
                {...register('specialty', { required: 'Choose a specialty.' })}
            >
                <option value="" disabled>{specialties.isPending ? 'Loading…' : 'Choose a specialty'}</option>
                {specialties.data?.map((s) => (
                    <option key={s.code} value={s.code}>{s.name}</option>
                ))}
            </SelectField>

            <Field
                label="Consultation length (minutes)"
                type="number"
                inputMode="numeric"
                placeholder="15"
                hint="Optional. Used to size this doctor's slots."
                error={errors.defaultConsultMinutes?.message}
                {...register('defaultConsultMinutes', {
                    setValueAs: (v: string) => (v === '' ? undefined : Number(v)), // empty → not sent
                    min: { value: 1, message: 'Use at least 1 minute.' },
                    max: { value: 120, message: 'Use 120 minutes or fewer.' },
                })}
            />

            <div className="mt-2 flex justify-end gap-2 border-t border-ground pt-4">
                <Button variant="secondary" onClick={onDone}>Cancel</Button>
                <Button type="submit" loading={isSubmitting}>{isSubmitting ? 'Adding…' : 'Add doctor'}</Button>
            </div>
        </form>
    )
}