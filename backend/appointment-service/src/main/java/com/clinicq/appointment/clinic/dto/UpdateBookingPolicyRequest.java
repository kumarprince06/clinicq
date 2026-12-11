package com.clinicq.appointment.clinic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record UpdateBookingPolicyRequest(

        @NotBlank @Size(max = 40) String timezone,

        @NotNull LocalTime releaseTime,

        @NotNull @Min(1) @Max(60) Integer bookingWindowDays
) {
}
