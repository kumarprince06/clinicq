import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Page } from '../../lib/types'
import type { CreateDoctorInput, CreateLeaveInput, Doctor, Leave, Schedule, ScheduleBlock, SpecialtyOption } from './types'

export type DoctorFilters = { active: boolean; page: number }

/** One place for query keys, so lists can be refreshed after a change. */
export const doctorKeys = {
  all: (clinicId: number) => ['clinics', clinicId, 'doctors'] as const,
  list: (clinicId: number, filters: DoctorFilters) => [...doctorKeys.all(clinicId), 'list', filters] as const,
  detail: (clinicId: number, doctorId: number) => [...doctorKeys.all(clinicId), doctorId] as const,
  schedule: (clinicId: number, doctorId: number) => [...doctorKeys.detail(clinicId, doctorId), 'schedule'] as const,
  leaves: (clinicId: number, doctorId: number) => [...doctorKeys.detail(clinicId, doctorId), 'leaves'] as const,
}

const doctorPath = (clinicId: number, doctorId: number) => `/clinics/${clinicId}/doctors/${doctorId}`

// ---- Doctors ----------------------------------------------------------------

export function useDoctors(clinicId: number, filters: DoctorFilters) {
  return useQuery({
    queryKey: doctorKeys.list(clinicId, filters),
    queryFn: () => {
      const params = new URLSearchParams({ active: String(filters.active), page: String(filters.page), size: '20' })
      return api.get<Page<Doctor>>(`/clinics/${clinicId}/doctors?${params}`)
    },
    placeholderData: keepPreviousData, // keep showing the old page while the next one loads
  })
}

export function useDoctor(clinicId: number, doctorId: number) {
  return useQuery({
    queryKey: doctorKeys.detail(clinicId, doctorId),
    queryFn: () => api.get<Doctor>(doctorPath(clinicId, doctorId)),
  })
}

/** The list only changes with a backend release, so fetch it once per visit. */
export function useSpecialties() {
  return useQuery({
    queryKey: ['specialties'],
    queryFn: () => api.get<SpecialtyOption[]>('/specialties'),
    staleTime: Infinity,
  })
}

export function useCreateDoctor(clinicId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: CreateDoctorInput) => api.post<Doctor>(`/clinics/${clinicId}/doctors`, input),
    // Every cached doctor list of this clinic is now out of date
    onSuccess: () => queryClient.invalidateQueries({ queryKey: doctorKeys.all(clinicId) }),
  })
}

export function useSetDoctorActive(clinicId: number, doctorId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (active: boolean) =>
      api.post<Doctor>(`${doctorPath(clinicId, doctorId)}/${active ? 'activate' : 'deactivate'}`),
    onSuccess: (doctor) => {
      queryClient.setQueryData(doctorKeys.detail(clinicId, doctorId), doctor) // the response IS the new state
      return queryClient.invalidateQueries({ queryKey: [...doctorKeys.all(clinicId), 'list'] })
    },
  })
}

// ---- Weekly schedule ----------------------------------------------------------

export function useSchedule(clinicId: number, doctorId: number) {
  return useQuery({
    queryKey: doctorKeys.schedule(clinicId, doctorId),
    queryFn: () => api.get<Schedule>(`${doctorPath(clinicId, doctorId)}/schedule`),
  })
}

export function useSaveSchedule(clinicId: number, doctorId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (blocks: ScheduleBlock[]) => api.put<Schedule>(`${doctorPath(clinicId, doctorId)}/schedule`, { blocks }),
    onSuccess: (schedule) => queryClient.setQueryData(doctorKeys.schedule(clinicId, doctorId), schedule),
  })
}

// ---- Leaves ---------------------------------------------------------------------

export function useLeaves(clinicId: number, doctorId: number) {
  return useQuery({
    queryKey: doctorKeys.leaves(clinicId, doctorId),
    queryFn: async () => (await api.get<{ leaves: Leave[] }>(`${doctorPath(clinicId, doctorId)}/leaves`)).leaves,
  })
}

export function useAddLeave(clinicId: number, doctorId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: CreateLeaveInput) => api.post<Leave>(`${doctorPath(clinicId, doctorId)}/leaves`, input),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: doctorKeys.leaves(clinicId, doctorId) }),
  })
}

export function useCancelLeave(clinicId: number, doctorId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (leaveId: number) => api.delete(`${doctorPath(clinicId, doctorId)}/leaves/${leaveId}`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: doctorKeys.leaves(clinicId, doctorId) }),
  })
}