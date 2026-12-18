import { useState } from 'react'
import { PageHeader } from '../../components/layout/PageHeader'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { DataTable, type Column } from '../../components/ui/DataTable'
import { EmptyState } from '../../components/ui/EmptyState'
import { Pill } from '../../components/ui/Pill'
import { ApiError } from '../../lib/api'
import { cn } from '../../lib/cn'
import { useClinicId } from '../auth/auth-context'
import { useDoctors } from './doctors-api'
import type { Doctor } from './types'
import { AddDoctorDialog } from './AddDoctorDialog'
import { Link } from 'react-router'

const columns: Column<Doctor>[] = [
  {
    header: 'Doctor',
    cell: (d) => (
      <div className="flex items-center gap-3">
        <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-primary-soft text-sm font-bold text-primary-hover">
          {d.firstName[0]}{d.lastName[0]}
        </span>
        <Link to={`/doctors/${d.id}`} className="font-semibold text-text no-underline hover:text-primary hover:underline">
          Dr. {d.firstName} {d.lastName}
        </Link>
      </div>
    ),
  },
  { header: 'Specialty', cell: (d) => d.specialtyName },
  { header: 'Consultation', cell: (d) => `${d.defaultConsultMinutes} min` },
  {
    header: 'Status',
    cell: (d) => <Pill tone={d.active ? 'success' : 'neutral'}>{d.active ? 'Active' : 'Inactive'}</Pill>,
  },
]

export function DoctorsPage() {
  const clinicId = useClinicId()
  const [active, setActive] = useState(true)
  const [page, setPage] = useState(0)
  const [adding, setAdding] = useState(false)
  const { data, isPending, isError, error, refetch, isFetching } = useDoctors(clinicId, { active, page })

  function showStatus(value: boolean) {
    setActive(value)
    setPage(0) // a new filter starts at the first page
  }

  return (
    <>
      <PageHeader
        title="Doctors"
        description="Patients can book only active doctors with a weekly schedule."
        actions={<Button onClick={() => setAdding(true)}>Add doctor</Button>}
      />

      <div role="group" aria-label="Status" className="mb-4 inline-flex gap-1 rounded-xl bg-line p-1">
        {[true, false].map((value) => (
          <button
            key={String(value)}
            type="button"
            aria-pressed={active === value}
            onClick={() => showStatus(value)}
            className={cn(
              'min-h-9 cursor-pointer rounded-[9px] px-4 text-sm',
              active === value ? 'bg-white font-semibold text-text shadow-sm' : 'font-medium text-text-2',
            )}
          >
            {value ? 'Active' : 'Inactive'}
          </button>
        ))}
      </div>

      {isError ? (
        <Banner
          title="Couldn't load doctors"
          action={<Button variant="secondary" onClick={() => refetch()}>Try again</Button>}
        >
          {error instanceof ApiError ? error.message : 'Something went wrong.'}
        </Banner>
      ) : !isPending && data.content.length === 0 ? (
        active ? (
          <EmptyState title="No doctors yet" action={<Button onClick={() => setAdding(true)}>Add doctor</Button>}>
            Add your first doctor and set their hours. Patients can book as soon as a schedule is saved.
          </EmptyState>
        ) : (
          <EmptyState title="No inactive doctors">Doctors you deactivate will appear here.</EmptyState>
        )
      ) : (
        <>
          <DataTable columns={columns} rows={data?.content ?? []} rowKey={(d) => d.id} loading={isPending} />
          {data && data.totalPages > 1 && (
            <div className="mt-4 flex items-center justify-between gap-3 text-sm text-muted">
              <span>
                Page {data.page + 1} of {data.totalPages} · {data.totalElements} doctors
                {isFetching && ' · updating…'}
              </span>
              <div className="flex gap-2">
                <Button variant="secondary" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>Previous</Button>
                <Button variant="secondary" disabled={page + 1 >= data.totalPages} onClick={() => setPage((p) => p + 1)}>Next</Button>
              </div>
            </div>
          )}
        </>
      )}
      <AddDoctorDialog open={adding} onClose={() => setAdding(false)} />
    </>
  )
}