export type Role = 'CLINIC_ADMIN' | 'DOCTOR' | 'RECEPTIONIST' | 'PATIENT'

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