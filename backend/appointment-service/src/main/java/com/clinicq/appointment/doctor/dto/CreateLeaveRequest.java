package com.clinicq.appointment.doctor.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateLeaveRequest(
        @NotNull LocalDate fromDate,
        @NotNull LocalDate toDate,
        @Size(max = 200) String reason
        ) {
}
