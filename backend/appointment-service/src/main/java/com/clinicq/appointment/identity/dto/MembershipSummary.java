package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.identity.enums.Role;

public record MembershipSummary(
        Long clinicId,
        String clinicName,
        Role role
) {
}
