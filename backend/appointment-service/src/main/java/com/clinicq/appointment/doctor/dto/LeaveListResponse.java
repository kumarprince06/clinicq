package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.entity.Leave;

import java.util.List;

public record LeaveListResponse(
        Long doctorId,
        List<LeaveResponse> leaves
) {
    public static LeaveListResponse of(Long doctorId, List<Leave> leaves) {
        return new LeaveListResponse(
                doctorId,
                leaves.stream().map(LeaveResponse::from).toList()
        );
    }

}
