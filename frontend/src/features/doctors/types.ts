export type Doctor = {
  id: number
  clinicId: number
  firstName: string
  lastName: string
  specialty: string // enum name, e.g. CARDIOLOGY
  specialtyName: string // display name, e.g. Cardiology
  defaultConsultMinutes: number
  active: boolean
  createdAt: string
}

/** GET /specialties */
export type SpecialtyOption = { code: string; name: string }

/** POST /clinics/{clinicId}/doctors */
export type CreateDoctorInput = {
  firstName: string
  lastName: string
  specialty: string
  defaultConsultMinutes?: number
}