package com.clinicq.appointment.booking.dto;

import com.clinicq.appointment.slot.entity.Slot;

import java.time.Instant;

public record HoldResponse(
        Long slotId,
        Long doctorId,
        Instant startsAt,
        Instant endsAt,
        Instant holdExpiresAt
) {

    public static HoldResponse from(Slot slot) {
        return new HoldResponse(
                slot.getId(),
                slot.getDoctorId(),
                slot.getStartsAt(),
                slot.getEndsAt(),
                slot.getHoldExpiresAt()
        );
    }
}
