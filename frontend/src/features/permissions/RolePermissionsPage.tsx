import { Fragment, useState } from 'react'
import { PageHeader } from '../../components/layout/PageHeader'
import { Banner } from '../../components/ui/Banner'
import { Button } from '../../components/ui/Button'
import { useToast } from '../../components/ui/toast-context'
import { ApiError } from '../../lib/api'
import { cn } from '../../lib/cn'
import { useClinicId } from '../auth/auth-context'
import { roleLabels, type Role } from '../auth/types'
import { permissionGroup, permissionLabel } from './labels'
import { useRolePermissions, useSaveRolePermissions } from './permissions-api'
import type { ClinicPermissions, Permission } from './types'

export function RolePermissionsPage() {
  const clinicId = useClinicId()
  const query = useRolePermissions(clinicId)

  return (
    <>
      <PageHeader
        title="Role permissions"
        description="Choose what each role can do here. Clinic admins always have everything, and staff changes stay admin-only so nobody can lock the clinic out."
      />
      {query.isPending && <div className="h-96 animate-pulse rounded-2xl bg-white ring-1 ring-line" />}
      {query.isError && (
        <Banner title="Couldn't load permissions" action={<Button variant="secondary" onClick={() => query.refetch()}>Try again</Button>}>
          {query.error instanceof ApiError ? query.error.message : 'Something went wrong.'}
        </Banner>
      )}
      {/* A new key after each refetch remounts the grid, so its draft starts again from the saved state */}
      {query.data && <PermissionsGrid key={query.dataUpdatedAt} clinicId={clinicId} data={query.data} />}
    </>
  )
}

type Draft = Record<Role, Set<Permission>>

/** Each role's permissions as a Set, for quick "has it?" checks. */
const toDraft = (data: ClinicPermissions) =>
  Object.fromEntries(data.roles.map((r) => [r.role, new Set(r.permissions)])) as Draft

function PermissionsGrid({ clinicId, data }: { clinicId: number; data: ClinicPermissions }) {
  const toast = useToast()
  const save = useSaveRolePermissions(clinicId)
  const saved = toDraft(data)
  const [draft, setDraft] = useState<Draft>(() => toDraft(data))

  const changedRoles = data.roles.filter((r) => r.editable && !sameSet(saved[r.role], draft[r.role]))
  const changeCount = changedRoles.reduce((n, r) => n + symmetricDifference(saved[r.role], draft[r.role]), 0)

  // Rows grouped by area, in the backend's order
  const grouped = new Map<string, ClinicPermissions['available']>()
  for (const option of data.available) {
    const group = permissionGroup(option.permission)
    grouped.set(group, [...(grouped.get(group) ?? []), option])
  }

  function toggle(role: Role, permission: Permission) {
    setDraft((current) => {
      const next = new Set(current[role]) // a new Set, never mutate state in place
      if (next.has(permission)) next.delete(permission)
      else next.add(permission)
      return { ...current, [role]: next }
    })
  }

  async function onSave() {
    try {
      await save.mutateAsync(changedRoles.map((r) => ({ role: r.role, permissions: [...draft[r.role]] })))
      toast({ title: 'Permissions saved', message: 'Staff get them at their next sign-in or within 15 minutes.' })
    } catch (error) {
      toast({ tone: 'error', title: "Couldn't save all changes", message: error instanceof ApiError ? error.message : 'Try again in a minute.' })
    }
  }

  return (
    <div className="pb-28">
      <div className="overflow-x-auto rounded-2xl bg-white ring-1 ring-line">
        <table className="w-full min-w-180 border-collapse">
          <thead>
            <tr>
              <th scope="col" className="w-1/2 border-b border-line px-5 py-4 text-left text-sm font-semibold">Permission</th>
              {data.roles.map((r) => (
                <th key={r.role} scope="col" className="border-b border-line px-5 py-4 text-center text-sm font-semibold">
                  {roleLabels[r.role]}
                  {!r.editable && <span className="mt-1 block text-xs font-medium text-muted">Always all</span>}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {[...grouped].map(([group, options]) => (
              <Fragment key={group}>
                <tr>
                  <th colSpan={data.roles.length + 1} scope="colgroup"
                    className="bg-[#f7fafa] px-5 py-2.5 text-left text-xs font-bold tracking-wider text-muted uppercase">
                    {group}
                  </th>
                </tr>
                {options.map(({ permission, grantable }) => (
                  <tr key={permission} className="border-b border-ground last:border-0">
                    <td className={cn('px-5 py-3 text-[15px]', !grantable && 'text-muted')}>
                      {permissionLabel(permission)}
                      {!grantable && <span className="block text-[13px]">Admin only</span>}
                    </td>
                    {data.roles.map((r) => {
                      const locked = !r.editable || !grantable
                      const checked = r.editable ? grantable && draft[r.role].has(permission) : true // admins always have everything
                      const changed = !locked && checked !== saved[r.role].has(permission)
                      return (
                        <td key={r.role} className="px-5 py-3 text-center">
                          <input
                            type="checkbox"
                            aria-label={`${roleLabels[r.role]}: ${permissionLabel(permission)}`}
                            checked={checked}
                            disabled={locked}
                            onChange={() => toggle(r.role, permission)}
                            className={cn('size-5 cursor-pointer accent-primary disabled:cursor-not-allowed disabled:opacity-50', changed && 'outline-3 outline-offset-2 outline-accent')}
                          />
                        </td>
                      )
                    })}
                  </tr>
                ))}
              </Fragment>
            ))}
          </tbody>
        </table>
      </div>

      {changeCount > 0 && (
        <div role="region" aria-label="Unsaved changes"
          className="fixed bottom-6 left-1/2 z-40 flex w-[min(760px,calc(100%-3rem))] -translate-x-1/2 flex-wrap items-center gap-4 rounded-2xl bg-ink px-5 py-3.5 text-white shadow-[0_20px_44px_rgba(10,31,36,0.3)] lg:left-[calc(50%+8.5rem)]">
          <span className="size-2.5 shrink-0 rounded-full bg-accent" />
          <div className="min-w-60 flex-1">
            <p className="m-0 font-semibold">{changeCount} unsaved {changeCount === 1 ? 'change' : 'changes'}</p>
            <p className="m-0 text-[13px] text-on-ink">Staff get them at their next sign-in or within 15 minutes.</p>
          </div>
          <Button variant="secondary" className="border-ink-line bg-transparent text-white hover:bg-ink-2" disabled={save.isPending}
            onClick={() => setDraft(toDraft(data))}>
            Discard
          </Button>
          <Button loading={save.isPending} onClick={onSave}>Save changes</Button>
        </div>
      )}
    </div>
  )
}

const sameSet = (a: Set<string>, b: Set<string>) => a.size === b.size && [...a].every((x) => b.has(x))
const symmetricDifference = (a: Set<string>, b: Set<string>) =>
  [...a].filter((x) => !b.has(x)).length + [...b].filter((x) => !a.has(x)).length