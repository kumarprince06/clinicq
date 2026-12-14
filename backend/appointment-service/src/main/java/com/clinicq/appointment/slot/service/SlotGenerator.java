package com.clinicq.appointment.slot.service;

import com.clinicq.appointment.doctor.entity.Leave;
import com.clinicq.appointment.doctor.entity.Schedule;
import com.clinicq.appointment.slot.entity.Slot;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure slot maths: one doctor, one date → that day's slots.
 * No Spring, no database, no clock: the same inputs always give the same output.
 */
public final class SlotGenerator {

    private SlotGenerator() {
    }   // utility class, never instantiated

    public static List<Slot> generateSlots(
            Long clinicId, Long doctorId,
            LocalDate date, List<Schedule> blocks,
            List<Leave> leaves, ZoneId zone,
            LocalTime releaseTime, int windowDays
    ) {
        // Rule 2: no slots on a leave day
        boolean onLeave = leaves.stream().anyMatch(leave -> leave.covers(date));
        if (onLeave) {
            return List.of();
        }

        // Rule 5: every slot of this date opens at the same moment
        Instant releasedAt = releaseMoment(date, zone, releaseTime, windowDays);

        DayOfWeek day = date.getDayOfWeek();
        List<Slot> slots = new ArrayList<>();

        for (Schedule block : blocks) {
            // Rule 1: only this weekday's blocks
            if (block.getDayOfWeek() != day) {
                continue;
            }

            // Rule 3: how many whole slots fit in the block
            long blockMinutes = java.time.Duration.between(block.getStartTime(), block.getEndTime()).toMinutes();
            long count = blockMinutes / block.getSlotMinutes();

            for (int i = 0; i < count; i++) {
                LocalTime start = block.getStartTime().plusMinutes((long) i * block.getSlotMinutes());
                LocalTime end = start.plusMinutes(block.getSlotMinutes());

                // Rule 4: "09:20 on 21 Dec in the clinic" → one exact moment
                slots.add(new Slot(clinicId, doctorId,
                        toInstant(date, start, zone),
                        toInstant(date, end, zone),
                        releasedAt));
            }
        }

        slots.sort(Comparator.comparing(Slot::getStartsAt));
        return slots;
    }

    private static Instant toInstant(LocalDate date, LocalTime time, ZoneId zone) {
        return ZonedDateTime.of(date, time, zone).toInstant();
    }

    /** When slots for `date` open: windowDays earlier, at the clinic's release time. */
    public static Instant releaseMoment(LocalDate date, ZoneId zone, LocalTime releaseTime, int windowDays) {
        return ZonedDateTime.of(date.minusDays(windowDays), releaseTime, zone).toInstant();
    }
}
