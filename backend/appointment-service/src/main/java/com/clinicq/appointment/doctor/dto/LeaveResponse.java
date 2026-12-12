package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.entity.Leave;

import java.time.Instant;
import java.time.LocalDate;

public record LeaveResponse(
        Long id,
        Long doctorId,
        LocalDate fromDate,
        LocalDate toDate,
        String reason,
        Instant createdAt
) {

    public static LeaveResponse from(Leave leave) {
        return new LeaveResponse(
                leave.getId(),
                leave.getDoctor().getId(),
                leave.getFromDate(),
                leave.getToDate(),
                leave.getReason(),
                leave.getCreatedAt()
        );
    }
}
