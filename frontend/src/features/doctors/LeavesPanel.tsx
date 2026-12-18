import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { ConfirmDialog } from '../../components/ui/ConfirmDialog'
import { Field } from '../../components/ui/Field'
import { useToast } from '../../components/ui/toast-context'
import { ApiError } from '../../lib/api'
import { formatDate } from '../../lib/dates'
import { showFormError } from '../../lib/form-errors'
import { useAddLeave, useCancelLeave, useLeaves } from './doctors-api'
import type { CreateLeaveInput, Leave } from './types'

type LeavesPanelProps = { clinicId: number; doctorId: number }

export function LeavesPanel({ clinicId, doctorId }: LeavesPanelProps) {
  const leaves = useLeaves(clinicId, doctorId)
  const [toCancel, setToCancel] = useState<Leave | null>(null)

  return (
    <section className="flex flex-col gap-4 rounded-2xl bg-white p-5 ring-1 ring-line">
      <div>
        <h2 className="text-xl font-bold">Leaves</h2>
        <p className="mt-1 mb-0 text-sm text-muted">No slots are offered on leave days.</p>
      </div>

      {leaves.isPending && <div className="h-16 animate-pulse rounded-xl bg-ground" />}
      {leaves.isError && (
        <Banner title="Couldn't load leaves">
          {leaves.error instanceof ApiError ? leaves.error.message : 'Something went wrong.'}
        </Banner>
      )}
      {leaves.data?.length === 0 && <p className="m-0 text-sm text-hint">No upcoming leaves.</p>}

      {leaves.data && leaves.data.length > 0 && (
        <ul className="m-0 flex list-none flex-col gap-2.5 p-0">
          {leaves.data.map((leave) => (
            <li key={leave.id} className="flex items-center gap-3 rounded-xl px-3.5 py-3 ring-1 ring-line">
              <DateBadge isoDate={leave.fromDate} />
              <div className="min-w-0 flex-1">
                <p className="m-0 font-semibold">
                  {leave.fromDate === leave.toDate ? formatDate(leave.fromDate) : `${formatDate(leave.fromDate)} – ${formatDate(leave.toDate)}`}
                </p>
                <p className="m-0 truncate text-sm text-muted">{leave.reason || 'No reason given'}</p>
              </div>
              <Button variant="ghost" className="text-danger hover:bg-danger-soft" onClick={() => setToCancel(leave)}>Cancel</Button>
            </li>
          ))}
        </ul>
      )}

      <AddLeaveForm clinicId={clinicId} doctorId={doctorId} />

      <CancelLeaveDialog clinicId={clinicId} doctorId={doctorId} leave={toCancel} onClose={() => setToCancel(null)} />
    </section>
  )
}

function AddLeaveForm({ clinicId, doctorId }: LeavesPanelProps) {
  const toast = useToast()
  const addLeave = useAddLeave(clinicId, doctorId)
  const [formError, setFormError] = useState<string | null>(null)
  const { register, handleSubmit, reset, setError, getValues, formState: { errors, isSubmitting } } = useForm<CreateLeaveInput>()

  async function onSubmit(values: CreateLeaveInput) {
    setFormError(null)
    try {
      await addLeave.mutateAsync({ ...values, reason: values.reason?.trim() || undefined })
      reset()
      toast({ title: 'Leave added', message: 'No slots will be offered on those days.' })
    } catch (error) {
      setFormError(showFormError(error, setError))
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit(onSubmit)} className="flex flex-col gap-3 rounded-xl bg-[#f7fafa] p-4">
      <h3 className="text-base font-bold">Add a leave</h3>
      {formError && <Banner title={formError} />}
      <div className="grid gap-3 sm:grid-cols-2">
        <Field label="From" type="date" error={errors.fromDate?.message} {...register('fromDate', { required: 'Choose the first day.' })} />
        <Field
          label="To"
          type="date"
          error={errors.toDate?.message}
          {...register('toDate', {
            required: 'Choose the last day.',
            validate: (to) => !getValues('fromDate') || to >= getValues('fromDate') || 'The end date is before the start date.',
          })}
        />
      </div>
      <Field
        label="Reason (optional)"
        placeholder="e.g. Medical conference"
        error={errors.reason?.message}
        {...register('reason', { maxLength: { value: 200, message: 'Use 200 characters or fewer.' } })}
      />
      <Button type="submit" loading={isSubmitting}>Add leave</Button>
    </form>
  )
}

function CancelLeaveDialog({ clinicId, doctorId, leave, onClose }: LeavesPanelProps & { leave: Leave | null; onClose: () => void }) {
  const toast = useToast()
  const cancelLeave = useCancelLeave(clinicId, doctorId)

  async function confirm() {
    if (!leave) return
    try {
      await cancelLeave.mutateAsync(leave.id)
      toast({ title: 'Leave cancelled', message: 'Those days are bookable again.' })
    } catch (error) {
      toast({ tone: 'error', title: "Couldn't cancel the leave", message: error instanceof ApiError ? error.message : 'Try again in a minute.' })
    }
    onClose()
  }

  return (
    <ConfirmDialog
      open={leave !== null}
      title="Cancel this leave?"
      confirmLabel="Cancel leave"
      loading={cancelLeave.isPending}
      onConfirm={confirm}
      onClose={onClose}
    >
      {leave && <>Patients will be able to book {formatDate(leave.fromDate)}{leave.toDate !== leave.fromDate && ` – ${formatDate(leave.toDate)}`} again.</>}
    </ConfirmDialog>
  )
}

function DateBadge({ isoDate }: { isoDate: string }) {
  const [, m, d] = isoDate.split('-').map(Number)
  const month = new Date(2000, m - 1, 1).toLocaleDateString('en-IN', { month: 'short' }).toUpperCase()
  return (
    <div className="w-13 shrink-0 rounded-[10px] bg-primary-soft py-1.5 text-center text-primary-hover">
      <div className="font-mono text-lg font-bold leading-none">{d}</div>
      <div className="mt-1 text-[11px] font-bold tracking-wider">{month}</div>
    </div>
  )
}