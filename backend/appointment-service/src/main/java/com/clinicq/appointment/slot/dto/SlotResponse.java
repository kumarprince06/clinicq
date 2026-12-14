package com.clinicq.appointment.slot.dto;

import com.clinicq.appointment.slot.entity.Slot;

import java.time.OffsetDateTime;
import java.time.ZoneId;

public record SlotResponse(
        Long id,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt

) {
    public static  SlotResponse from(Slot slot, ZoneId zone) {
        return new SlotResponse(
                slot.getId(),
                slot.getStartsAt().atZone(zone).toOffsetDateTime(),
                slot.getEndsAt().atZone(zone).toOffsetDateTime()

        );
    }
}
