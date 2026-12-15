package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.clinic.dto.CreateClinicRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ClinicSignupRequest(
        @NotNull @Valid CreateClinicRequest clinic,   // ← this existing DTO, unchanged
        @NotNull @Valid RegisterRequest admin
) {
}
