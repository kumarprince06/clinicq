export type Role = 'CLINIC_ADMIN' | 'DOCTOR' | 'RECEPTIONIST'

export type MembershipSummary = {
  clinicId: number
  clinicName: string
  role: Role
}

export type AuthResponse = {
  accessToken: string
  expiresAt: string
  clinicId: number | null
  role: Role | null
  memberships: MembershipSummary[]
}

/** GET /auth/me */
export type Me = {
  id: number
  firstName: string
  lastName: string
  email: string
  phone: string
  clinicId: number | null
  role: Role | null
  memberships: MembershipSummary[]
}

export const roleLabels: Record<Role, string> = {
  CLINIC_ADMIN: 'Clinic admin',
  DOCTOR: 'Doctor',
  RECEPTIONIST: 'Receptionist',
}

/** Spring's paged list, as our PageResponse<T> record sends it. */
export type Page<T> = {
  content: T[]
  page: number // 0-based
  size: number
  totalElements: number
  totalPages: number
}