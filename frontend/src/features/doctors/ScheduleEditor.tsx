import { useState, type ComponentProps } from 'react'
import { useFieldArray, useForm, type UseFormSetError } from 'react-hook-form'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { useToast } from '../../components/ui/toast-context'
import { toMinutes } from '../../lib/dates'
import { showFormError } from '../../lib/form-errors'
import { cn } from '../../lib/cn'
import { useSaveSchedule } from './doctors-api'
import { DAYS, type DayOfWeek, type ScheduleBlock } from './types'

type WeekForm = { blocks: ScheduleBlock[] }

const SLOT_CHOICES = [5, 10, 15, 20, 30, 45, 60]
const dayName = (day: DayOfWeek) => day.charAt(0) + day.slice(1).toLowerCase()

type ScheduleEditorProps = {
  clinicId: number
  doctorId: number
  initialBlocks: ScheduleBlock[]
  defaultSlotMinutes: number
}

export function ScheduleEditor({ clinicId, doctorId, initialBlocks, defaultSlotMinutes }: ScheduleEditorProps) {
  const toast = useToast()
  const saveSchedule = useSaveSchedule(clinicId, doctorId)
  const [formError, setFormError] = useState<string | null>(null)

  const { register, control, handleSubmit, reset, setError, formState: { errors, isDirty, isSubmitting } } =
    useForm<WeekForm>({ defaultValues: { blocks: initialBlocks } })
  // One flat array of blocks; each row remembers its index for register() and remove()
  const { fields, append, remove } = useFieldArray({ control, name: 'blocks' })

  async function onSubmit(values: WeekForm) {
    setFormError(null)
    if (!checkWeek(values.blocks, setError)) {
      setFormError("The week wasn't saved. Fix the highlighted hours and save again.")
      return
    }
    try {
      const saved = await saveSchedule.mutateAsync(values.blocks)
      reset({ blocks: saved.blocks.map(({ dayOfWeek, startTime, endTime, slotMinutes }) => ({ dayOfWeek, startTime, endTime, slotMinutes })) })
      toast({ title: 'Schedule saved', message: 'New slots appear for patients right away.' })
    } catch (error) {
      setFormError(showFormError(error, setError))
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit(onSubmit)} className="overflow-hidden rounded-2xl bg-white ring-1 ring-line">
      <div className="p-5 pb-4">
        <h2 className="text-xl font-bold">Weekly schedule</h2>
        <p className="mt-1 mb-0 text-sm text-muted">Slots are made from these hours every week. Blocks on the same day can touch but not overlap.</p>
      </div>
      {formError && <Banner className="mx-5 mb-4" title={formError} />}

      {DAYS.map((day) => {
        const rows = fields.map((field, index) => ({ field, index })).filter(({ field }) => field.dayOfWeek === day)
        return (
          <div key={day} className="flex flex-wrap gap-4 border-t border-ground px-5 py-4">
            <span className="w-28 pt-2.5 font-semibold">{dayName(day)}</span>
            <div className="flex min-w-72 flex-1 flex-col gap-3">
              {rows.length === 0 && <span className="pt-2.5 text-sm text-hint">Day off</span>}
              {rows.map(({ field, index }) => {
                const rowErrors = errors.blocks?.[index]
                const message = rowErrors?.startTime?.message ?? rowErrors?.endTime?.message ?? rowErrors?.slotMinutes?.message
                const label = `${dayName(day)} block ${rows.findIndex((r) => r.index === index) + 1}`
                return (
                  <div key={field.id} className={cn('flex flex-col gap-1.5', message && '-m-2 rounded-xl bg-danger-soft/50 p-2')}>
                    <div className="flex flex-wrap items-center gap-2">
                      <TimeInput label={`${label} start`} invalid={!!rowErrors?.startTime} {...register(`blocks.${index}.startTime`, { required: 'Enter a start time.' })} />
                      <span aria-hidden="true">–</span>
                      <TimeInput label={`${label} end`} invalid={!!rowErrors?.endTime} {...register(`blocks.${index}.endTime`, { required: 'Enter an end time.' })} />
                      <select
                        aria-label={`${label} slot length`}
                        className="min-h-11 cursor-pointer rounded-[10px] border border-line-strong bg-white px-3 text-sm"
                        {...register(`blocks.${index}.slotMinutes`, { valueAsNumber: true })}
                      >
                        {SLOT_CHOICES.map((m) => <option key={m} value={m}>{m} min slots</option>)}
                      </select>
                      <button
                        type="button"
                        onClick={() => remove(index)}
                        aria-label={`Remove ${label}`}
                        className="flex size-11 cursor-pointer items-center justify-center rounded-lg text-hint hover:bg-ground hover:text-danger"
                      >
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2} strokeLinecap="round" aria-hidden="true" className="size-5">
                          <path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13" />
                        </svg>
                      </button>
                    </div>
                    {message && <p className="m-0 text-[13px] font-medium text-danger">{message}</p>}
                  </div>
                )
              })}
              <button
                type="button"
                onClick={() => append({ dayOfWeek: day, startTime: '09:00', endTime: '13:00', slotMinutes: SLOT_CHOICES.includes(defaultSlotMinutes) ? defaultSlotMinutes : 15 })}
                className="cursor-pointer self-start text-sm font-semibold text-primary hover:text-primary-hover"
              >
                + Add hours
              </button>
            </div>
          </div>
        )
      })}

      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-line bg-[#f7fafa] px-5 py-4">
        <span className="flex items-center gap-2 text-sm text-text-2">
          {isDirty ? <><span className="size-2 rounded-full bg-accent" />Unsaved changes</> : 'All changes saved'}
        </span>
        <div className="flex gap-2">
          <Button variant="secondary" disabled={!isDirty || isSubmitting} onClick={() => { reset(); setFormError(null) }}>Discard</Button>
          <Button type="submit" disabled={!isDirty} loading={isSubmitting}>Save week</Button>
        </div>
      </div>
    </form>
  )
}

function TimeInput({ label, invalid, ...props }: ComponentProps<'input'> & { label: string; invalid: boolean }) {
  return (
    <input
      type="time"
      step={300}
      aria-label={label}
      aria-invalid={invalid || undefined}
      className={cn(
        'min-h-11 w-32 rounded-[10px] border bg-white px-3 text-sm outline-none',
        invalid ? 'border-danger ring-3 ring-danger-soft' : 'border-line-strong focus:border-primary focus:ring-3 focus:ring-primary-soft',
      )}
      {...props}
    />
  )
}

/**
 * The same rules as the backend's ScheduleService, checked first so the person sees
 * which block is wrong. The backend still checks everything (422 if not).
 */
function checkWeek(blocks: ScheduleBlock[], setError: UseFormSetError<WeekForm>): boolean {
  let ok = true
  const fail = (index: number, field: 'startTime' | 'endTime', message: string) => {
    setError(`blocks.${index}.${field}`, { type: 'week', message })
    ok = false
  }

  blocks.forEach((b, i) => {
    const length = toMinutes(b.endTime) - toMinutes(b.startTime)
    if (length <= 0) fail(i, 'endTime', 'End time must be after the start time.')
    else if (length % b.slotMinutes !== 0) fail(i, 'endTime', `${length} minutes doesn't divide into ${b.slotMinutes}-minute slots.`)
  })

  for (const day of DAYS) {
    const sameDay = blocks
      .map((b, index) => ({ ...b, index }))
      .filter((b) => b.dayOfWeek === day)
      .sort((a, b) => toMinutes(a.startTime) - toMinutes(b.startTime))
    for (let k = 1; k < sameDay.length; k++) {
      const prev = sameDay[k - 1]
      const curr = sameDay[k]
      if (toMinutes(prev.endTime) > toMinutes(curr.startTime)) {
        fail(curr.index, 'startTime', `Starts before the ${prev.startTime}–${prev.endTime} block ends. Start at ${prev.endTime} or later.`)
      }
    }
  }
  return ok
}