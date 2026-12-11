package com.clinicq.appointment.clinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateClinicRequest(
        @NotBlank @Size(max = 120) String name,

        @NotBlank @Size(max = 80) String area,

        @NotBlank @Size(max = 80) String city
) {
}
