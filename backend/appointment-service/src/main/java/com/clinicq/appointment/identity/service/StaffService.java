package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.exception.NotFoundException;
import com.clinicq.appointment.identity.dto.ChangeRoleRequest;
import com.clinicq.appointment.identity.dto.StaffResponse;
import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.repository.ClinicMembershipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StaffService {

    private final ClinicMembershipRepository clinicMembershipRepository;
    private final ClinicService clinicService;

    public List<StaffResponse> list(Long clinicId) {
        clinicService.ensureExists(clinicId);

        List<ClinicMembership> staffWithUsers = clinicMembershipRepository.findStaffWithUsers(clinicId);

        return staffWithUsers.stream()
                .map(StaffResponse::from)
                .toList();
    }

    @Transactional
    public StaffResponse changeRole(Long clinicId, Long userId, ChangeRoleRequest request) {
        ClinicMembership membership = findMembership(clinicId, userId);
        Role newRole = request.role();

        if (membership.getRole() == newRole) {
            return StaffResponse.from(membership);          // nothing to change
        }
        if (membership.isAdmin() && newRole != Role.CLINIC_ADMIN) {
            ensureAnotherAdmin(clinicId);                   // demoting an admin
        }
        membership.changeRole(newRole);                     // dirty checking writes the UPDATE at commit
        return StaffResponse.from(membership);
    }

    /** Ends the person's job at this clinic. Their account stays (other clinics, booking as a patient). */
    @Transactional
    public void remove(Long clinicId, Long userId) {
        ClinicMembership membership = findMembership(clinicId, userId);
        if (membership.isAdmin()) {
            ensureAnotherAdmin(clinicId);
        }
        clinicMembershipRepository.delete(membership);
    }

    private ClinicMembership findMembership(Long clinicId, Long userId) {
        clinicService.ensureExists(clinicId);
        return clinicMembershipRepository.findByUserIdAndClinicId(userId, clinicId)
                .orElseThrow(() -> new NotFoundException("Staff member", userId));
    }

    /**
     * The person being changed is one of the admins. Locks the admin rows (SELECT ... FOR UPDATE) so two
     * concurrent requests can't each see "2 admins" and together leave the clinic with none.
     */
    private void ensureAnotherAdmin(Long clinicId) {
        int admins = clinicMembershipRepository.lockByClinicIdAndRole(clinicId, Role.CLINIC_ADMIN).size();
        if (admins <= 1) {
            throw new BusinessException("A clinic must keep at least one admin.");
        }
    }
}
