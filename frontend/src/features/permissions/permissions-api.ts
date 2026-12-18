import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Role } from '../auth/types'
import type { ClinicPermissions, Permission } from './types'

const key = (clinicId: number) => ['clinics', clinicId, 'role-permissions'] as const
const path = (clinicId: number) => `/clinics/${clinicId}/role-permissions`

export function useRolePermissions(clinicId: number) {
  return useQuery({ queryKey: key(clinicId), queryFn: () => api.get<ClinicPermissions>(path(clinicId)) })
}

export function useSaveRolePermissions(clinicId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    // One PUT per changed role, one after the other
    mutationFn: async (changes: { role: Role; permissions: Permission[] }[]) => {
      for (const { role, permissions } of changes) {
        await api.put(`${path(clinicId)}/${role}`, { permissions })
      }
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: key(clinicId) }), // even after a failure: show what was saved
  })
}