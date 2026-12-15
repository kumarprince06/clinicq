package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.clinic.dto.ClinicResponse;

public record ClinicSignupResponse(
        ClinicResponse clinic,
        AuthResponse auth
) {
}
