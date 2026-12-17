import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Page } from '../../lib/types'
import type { Doctor } from './types'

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