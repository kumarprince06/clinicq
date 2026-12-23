package com.clinicq.appointment.booking.dto;

import jakarta.validation.constraints.NotNull;

public record HoldRequest(@NotNull Long slotId) {
}
