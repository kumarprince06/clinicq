package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.enums.Specialty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDoctorRequest(
        @NotBlank @Size(max = 60) @NotNull String firstName,
        @NotBlank @Size(max = 60) @NotNull String lastName,
        @NotNull Specialty specialty,
        @Min(1) @Max(120) @NotNull Integer defaultConsultMinutes
) {
}
