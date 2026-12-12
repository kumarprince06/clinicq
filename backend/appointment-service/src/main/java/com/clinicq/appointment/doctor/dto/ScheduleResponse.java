package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.entity.Schedule;

import java.util.Comparator;
import java.util.List;

public record ScheduleResponse(
        Long doctorId,
        List<ScheduleBlockResponse> blocks
) {
    // Week order: MONDAY..SUNDAY (enum order, not alphabetical), then by start time
    private static final Comparator<ScheduleBlockResponse> WEEK_ORDER =
            Comparator.comparing(ScheduleBlockResponse::dayOfWeek)
                    .thenComparing(ScheduleBlockResponse::startTime);

    public static ScheduleResponse of(Long doctorId, List<Schedule> schedules) {
        List<ScheduleBlockResponse> blocks = schedules.stream()
                .map(ScheduleBlockResponse::from)
                .sorted(WEEK_ORDER)
                .toList();
        return new ScheduleResponse(doctorId, blocks);
    }
}
