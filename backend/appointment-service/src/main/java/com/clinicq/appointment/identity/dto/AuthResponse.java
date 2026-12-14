package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.service.TokenService;

import java.time.Instant;
import java.util.List;

public record AuthResponse(
        String accessToken,
        Instant expiresAt,
        Long clinicId,
        Role role,
        List<MembershipSummary> memberships
) {
    /** Account token: no clinic chosen yet (patient, new user, or staff at several clinics). */
    public static AuthResponse forAccount(TokenService.IssuedToken token, List<MembershipSummary> memberships) {
        return new AuthResponse(token.value(), token.expiresAt(), null, null, memberships);
    }

    /** Clinic token: scoped to the chosen clinic, with the role held there. */
    public static AuthResponse forClinic(TokenService.IssuedToken token, ClinicMembership chosen,
                                         List<MembershipSummary> memberships) {
        return new AuthResponse(token.value(), token.expiresAt(), chosen.getClinicId(), chosen.getRole(), memberships);
    }
}
