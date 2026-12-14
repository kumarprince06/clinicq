package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.enums.Role;

import java.util.List;

public record MeResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        Long clinicId,
        Role role,
        List<MembershipSummary> memberships
) {
    public static MeResponse from(User user, Long clinicId, Role role, List<MembershipSummary> memberships) {
        return new MeResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                clinicId,
                role,
                memberships
        );
    }
}
