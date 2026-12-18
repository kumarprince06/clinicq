import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { ConfirmDialog } from '../../components/ui/ConfirmDialog'
import { Pill } from '../../components/ui/Pill'
import { useToast } from '../../components/ui/toast-context'
import { ApiError } from '../../lib/api'
import { useClinicId } from '../auth/auth-context'
import { useDoctor, useSchedule, useSetDoctorActive } from './doctors-api'
import { LeavesPanel } from './LeavesPanel'
import { ScheduleEditor } from './ScheduleEditor'
import type { Doctor } from './types'

export function DoctorDetailPage() {
  const clinicId = useClinicId()
  const doctorId = Number(useParams().doctorId)
  const doctor = useDoctor(clinicId, doctorId)
  const schedule = useSchedule(clinicId, doctorId)

  if (doctor.isPending) return <div className="h-28 animate-pulse rounded-2xl bg-white ring-1 ring-line" />
  if (doctor.isError) {
    return (
      <Banner title={doctor.error instanceof ApiError && doctor.error.status === 404 ? 'This doctor was not found' : "Couldn't load this doctor"}>
        {doctor.error instanceof ApiError ? doctor.error.message : 'Something went wrong.'} <Link to="/doctors">Back to doctors</Link>
      </Banner>
    )
  }

  return (
    <div className="flex flex-col gap-5">
      <nav aria-label="Breadcrumb" className="text-sm text-muted">
        <Link to="/doctors">Doctors</Link> <span aria-hidden="true">/</span> Dr. {doctor.data.firstName} {doctor.data.lastName}
      </nav>

      <DoctorHeader clinicId={clinicId} doctor={doctor.data} />

      <div className="flex flex-wrap items-start gap-5">
        <div className="min-w-0 flex-[2_1_520px]">
          {schedule.isPending && <div className="h-96 animate-pulse rounded-2xl bg-white ring-1 ring-line" />}
          {schedule.isError && (
            <Banner title="Couldn't load the schedule">
              {schedule.error instanceof ApiError ? schedule.error.message : 'Something went wrong.'}
            </Banner>
          )}
          {schedule.data && (
            <ScheduleEditor
              clinicId={clinicId}
              doctorId={doctorId}
              initialBlocks={schedule.data.blocks.map(({ dayOfWeek, startTime, endTime, slotMinutes }) => ({ dayOfWeek, startTime, endTime, slotMinutes }))}
              defaultSlotMinutes={doctor.data.defaultConsultMinutes}
            />
          )}
        </div>
        <div className="min-w-0 flex-[1_1_300px]">
          <LeavesPanel clinicId={clinicId} doctorId={doctorId} />
        </div>
      </div>
    </div>
  )
}

function DoctorHeader({ clinicId, doctor }: { clinicId: number; doctor: Doctor }) {
  const toast = useToast()
  const setActive = useSetDoctorActive(clinicId, doctor.id)
  const [confirming, setConfirming] = useState(false)
  const name = `Dr. ${doctor.firstName} ${doctor.lastName}`

  async function changeStatus(active: boolean) {
    try {
      await setActive.mutateAsync(active)
      toast({ title: active ? `${name} is active again` : `${name} deactivated`, message: active ? 'Patients can book again.' : 'Patients can no longer book.' })
    } catch (error) {
      toast({ tone: 'error', title: "Couldn't change the status", message: error instanceof ApiError ? error.message : 'Try again in a minute.' })
    }
    setConfirming(false)
  }

  return (
    <div className="flex flex-wrap items-center gap-4 rounded-2xl bg-white p-5 ring-1 ring-line">
      <span className="flex size-14 items-center justify-center rounded-full bg-ink font-heading text-lg font-bold text-white">
        {doctor.firstName[0]}{doctor.lastName[0]}
      </span>
      <div className="min-w-60 flex-1">
        <h1 className="text-2xl font-bold sm:text-3xl">{name}</h1>
        <p className="m-0 text-muted">{doctor.specialtyName} · {doctor.defaultConsultMinutes} min consultations</p>
      </div>
      <Pill tone={doctor.active ? 'success' : 'neutral'}>{doctor.active ? 'Active · bookable' : 'Inactive'}</Pill>
      {doctor.active ? (
        <Button variant="secondary" className="text-danger" onClick={() => setConfirming(true)}>Deactivate</Button>
      ) : (
        <Button variant="secondary" loading={setActive.isPending} onClick={() => changeStatus(true)}>Activate</Button>
      )}

      <ConfirmDialog
        open={confirming}
        title={`Deactivate ${name}?`}
        confirmLabel="Deactivate"
        loading={setActive.isPending}
        onConfirm={() => changeStatus(false)}
        onClose={() => setConfirming(false)}
      >
        Patients won't be able to book this doctor. Existing bookings stay as they are, and you can activate the doctor again any time.
      </ConfirmDialog>
    </div>
  )
}