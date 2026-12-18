import type { Role } from '../auth/types'

/** The backend's Permission enum names, e.g. DOCTOR_CREATE. Kept as string so new ones still show. */
export type Permission = string

/** GET /clinics/{clinicId}/role-permissions */
export type ClinicPermissions = {
  roles: { role: Role; editable: boolean; permissions: Permission[] }[]
  /** Every permission; grantable = false means admin-only (never a checkbox for other roles). */
  available: { permission: Permission; grantable: boolean }[]
}