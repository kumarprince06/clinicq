package com.clinicq.appointment.doctor.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateScheduleRequest(
        @NotNull @Size(max = 50)  List<@Valid ScheduleBlockRequest> blocks
        ) {
}
