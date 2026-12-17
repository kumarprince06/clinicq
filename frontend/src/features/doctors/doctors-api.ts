import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Page } from '../../lib/types'
import type { CreateDoctorInput, Doctor, SpecialtyOption } from './types'

export type DoctorFilters = { active: boolean; page: number }

/** One place for query keys, so lists can be refreshed after a change. */
export const doctorKeys = {
  all: (clinicId: number) => ['clinics', clinicId, 'doctors'] as const,
  list: (clinicId: number, filters: DoctorFilters) => [...doctorKeys.all(clinicId), filters] as const,
}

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