package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.entity.Schedule;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record ScheduleBlockResponse(
        Long id,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        int slotMinutes
) {
    public static ScheduleBlockResponse from(Schedule schedule) {
        return new ScheduleBlockResponse(
                schedule.getId(),
                schedule.getDayOfWeek(),
                schedule.getStartTime(),
                schedule.getEndTime(),
                schedule.getSlotMinutes()
        );
    }
}
