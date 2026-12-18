import { useState } from 'react'
import { PageHeader } from '../../components/layout/PageHeader'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { ConfirmDialog } from '../../components/ui/ConfirmDialog'
import { DataTable, type Column } from '../../components/ui/DataTable'
import { Pill } from '../../components/ui/Pill'
import { useToast } from '../../components/ui/toast-context'
import { ApiError } from '../../lib/api'
import { useAuth, useClinicId } from '../auth/auth-context'
import { roleLabels, type Role } from '../auth/types'
import { AddStaffDialog } from './AddStaffDialog'
import { useChangeRole, useRemoveStaff, useResendInvite, useStaff } from './staff-api'
import type { StaffMember } from './types'

const errorText = (e: unknown) => (e instanceof ApiError ? e.message : 'Try again in a minute.')

export function StaffPage() {
  const clinicId = useClinicId()
  const { me } = useAuth()
  const toast = useToast()
  const staff = useStaff(clinicId)
  const changeRole = useChangeRole(clinicId)
  const resendInvite = useResendInvite(clinicId)
  const removeStaff = useRemoveStaff(clinicId)
  const [adding, setAdding] = useState(false)
  const [toRemove, setToRemove] = useState<StaffMember | null>(null)

  async function onRoleChange(member: StaffMember, role: Role) {
    try {
      await changeRole.mutateAsync({ userId: member.userId, role })
      toast({ title: `${member.firstName} is now ${roleLabels[role]}`, message: 'It applies at their next sign-in or within 15 minutes.' })
    } catch (e) {
      toast({ tone: 'error', title: "Couldn't change the role", message: errorText(e) }) // e.g. "A clinic must keep at least one admin."
    }
  }

  async function onResend(member: StaffMember) {
    try {
      await resendInvite.mutateAsync(member.userId)
      toast({ tone: 'info', title: `New invitation sent to ${member.email}`, message: 'The old link no longer works.' })
    } catch (e) {
      toast({ tone: 'error', title: "Couldn't resend the invitation", message: errorText(e) })
    }
  }

  async function onRemove() {
    if (!toRemove) return
    try {
      await removeStaff.mutateAsync(toRemove.userId)
      toast({ title: `${toRemove.firstName} removed`, message: 'Their account stays; they just no longer work here.' })
    } catch (e) {
      toast({ tone: 'error', title: "Couldn't remove", message: errorText(e) })
    }
    setToRemove(null)
  }

  const columns: Column<StaffMember>[] = [
    {
      header: 'Name',
      cell: (m) => (
        <div className="flex flex-col">
          <span className="font-semibold">
            {m.firstName} {m.lastName} {m.userId === me?.id && <span className="font-medium text-muted">(you)</span>}
          </span>
          <span className="text-[13px] text-muted">{m.email}</span>
        </div>
      ),
    },
    {
      header: 'Role',
      cell: (m) =>
        m.userId === me?.id ? (
          roleLabels[m.role] // you can't change your own role here
        ) : (
          <select
            aria-label={`Role of ${m.firstName} ${m.lastName}`}
            value={m.role}
            disabled={changeRole.isPending}
            onChange={(e) => onRoleChange(m, e.target.value as Role)}
            className="min-h-10 cursor-pointer rounded-[10px] border border-line-strong bg-white px-2.5 text-sm"
          >
            {(Object.keys(roleLabels) as Role[]).map((r) => <option key={r} value={r}>{roleLabels[r]}</option>)}
          </select>
        ),
    },
    {
      header: 'Status',
      cell: (m) => (m.status === 'ACTIVE' ? <Pill tone="success">Active</Pill> : <Pill tone="warning">Invited · link sent</Pill>),
    },
    {
      header: 'Actions',
      className: 'text-right',
      cell: (m) =>
        m.userId === me?.id ? null : (
          <div className="flex justify-end gap-1">
            {m.status === 'INVITED' && (
              <Button variant="ghost" loading={resendInvite.isPending && resendInvite.variables === m.userId} onClick={() => onResend(m)}>
                Resend invite
              </Button>
            )}
            <Button variant="ghost" className="text-danger hover:bg-danger-soft" onClick={() => setToRemove(m)}>Remove</Button>
          </div>
        ),
    },
  ]

  return (
    <>
      <PageHeader
        title="Staff"
        description="Everyone who works here. People set their own passwords through the invitation link."
        actions={<Button onClick={() => setAdding(true)}>Add staff member</Button>}
      />

      {staff.isError ? (
        <Banner title="Couldn't load staff" action={<Button variant="secondary" onClick={() => staff.refetch()}>Try again</Button>}>
          {errorText(staff.error)}
        </Banner>
      ) : (
        <DataTable columns={columns} rows={staff.data ?? []} rowKey={(m) => m.userId} loading={staff.isPending} />
      )}

      <AddStaffDialog open={adding} onClose={() => setAdding(false)} />

      <ConfirmDialog
        open={toRemove !== null}
        title={`Remove ${toRemove?.firstName ?? ''} from this clinic?`}
        confirmLabel="Remove"
        loading={removeStaff.isPending}
        onConfirm={onRemove}
        onClose={() => setToRemove(null)}
      >
        They lose access to this clinic within 15 minutes (at their next token refresh). Their account stays, and you can add them again later.
      </ConfirmDialog>
    </>
  )
}