import type { Role } from '../auth/types'

export type StaffStatus = 'ACTIVE' | 'INVITED'

/** GET /clinics/{clinicId}/staff */
export type StaffMember = {
  userId: number
  firstName: string
  lastName: string
  email: string
  phone: string
  role: Role
  status: StaffStatus // INVITED = hasn't set a password yet
}

/** POST /clinics/{clinicId}/staff */
export type AddStaffInput = {
  firstName: string
  lastName: string
  email: string
  phone: string
  role: Role
}