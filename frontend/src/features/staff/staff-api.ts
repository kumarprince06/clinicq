import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Role } from '../auth/types'
import type { AddStaffInput, StaffMember } from './types'

export const staffKeys = {
    list: (clinicId: number) => ['clinics', clinicId, 'staff'] as const,
}

const staffPath = (clinicId: number) => `/clinics/${clinicId}/staff`

export function useStaff(clinicId: number) {
    return useQuery({
        queryKey: staffKeys.list(clinicId),
        queryFn: () => api.get<StaffMember[]>(staffPath(clinicId)),
    })
}

/** Every staff change refreshes the one list. */
function useStaffMutation<TInput, TResult>(clinicId: number, mutationFn: (input: TInput) => Promise<TResult>) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn,
        onSuccess: () => queryClient.invalidateQueries({ queryKey: staffKeys.list(clinicId) }),
    })
}

export const useAddStaff = (clinicId: number) =>
    useStaffMutation(clinicId, (input: AddStaffInput) => api.post<StaffMember>(staffPath(clinicId), input))

export const useChangeRole = (clinicId: number) =>
    useStaffMutation(clinicId, ({ userId, role }: { userId: number; role: Role }) =>
        api.put<StaffMember>(`${staffPath(clinicId)}/${userId}/role`, { role }))

export const useRemoveStaff = (clinicId: number) =>
    useStaffMutation(clinicId, (userId: number) => api.delete(`${staffPath(clinicId)}/${userId}`))

export function useResendInvite(clinicId: number) {
    // Nothing in the list changes, so no refresh
    return useMutation({
        mutationFn: (userId: number) => api.post<void>(`${staffPath(clinicId)}/${userId}/resend-invite`),
    })
}