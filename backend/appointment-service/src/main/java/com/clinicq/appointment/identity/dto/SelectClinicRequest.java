package com.clinicq.appointment.identity.dto;

import jakarta.validation.constraints.NotNull;

public record SelectClinicRequest(
        @NotNull Long clinicId
) {
}
