package com.clinicq.appointment.clinic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record CreateClinicRequest(

        @NotBlank @Size(max = 120) String name,

        @NotBlank @Size(max = 80) String area,

        @NotBlank @Size(max = 80) String city,

        @Size(max = 40) String timezone,

        LocalTime releaseTime,

        @Min(1) @Max(60) Integer bookingWindowDays
) {
}
