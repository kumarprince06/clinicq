package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.entity.Schedule;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record ScheduleBlockResponse(
        Long id,
        DayOfWeek dayOfWeek,
        @JsonFormat(pattern = "HH:mm") LocalTime startTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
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
