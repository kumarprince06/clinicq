package com.clinicq.appointment.slot.dto;

import com.clinicq.appointment.slot.entity.Slot;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

public record DaySlotsResponse(
        Long doctorId,
        LocalDate date,
        String timezone,
        boolean released,
        OffsetDateTime releasedAt,
        List<SlotResponse> slots
) {

    public static DaySlotsResponse of(Long doctorId, LocalDate date, ZoneId zone, boolean released,  Instant releaseAt, List<Slot> slots) {
        return new DaySlotsResponse(
                doctorId,
                date,
                zone.getId(),
                released,
                releaseAt.atZone(zone).toOffsetDateTime(),
                slots.stream().map(slot -> SlotResponse.from(slot, zone)).toList()
        );
    }
}
