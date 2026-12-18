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


export const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'] as const
export type DayOfWeek = (typeof DAYS)[number]

/** One block of working hours, e.g. Monday 09:00–13:00 in 15-minute slots. Times are "HH:mm". */
export type ScheduleBlock = {
  dayOfWeek: DayOfWeek
  startTime: string
  endTime: string
  slotMinutes: number
}

/** GET /schedule (blocks also carry an id; PUT doesn't need it) */
export type Schedule = { doctorId: number; blocks: (ScheduleBlock & { id: number })[] }

export type Leave = {
  id: number
  doctorId: number
  fromDate: string // "YYYY-MM-DD"
  toDate: string
  reason: string | null
  createdAt: string
}

export type CreateLeaveInput = { fromDate: string; toDate: string; reason?: string }