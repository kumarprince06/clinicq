package com.clinicq.appointment.doctor.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.doctor.dto.ScheduleResponse;
import com.clinicq.appointment.doctor.dto.UpdateScheduleRequest;
import com.clinicq.appointment.doctor.service.ScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/clinics/{clinicId}/doctors/{doctorId}/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    public ResponseEntity<ApiResponse<ScheduleResponse>> get(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.ok(scheduleService.get(clinicId, doctorId)));
    }

    // Replaces the whole week (200, not 201: nothing new is created as a resource)
    @PutMapping
    public ResponseEntity<ApiResponse<ScheduleResponse>> replace(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @Valid @RequestBody UpdateScheduleRequest request) {
        ScheduleResponse updated = scheduleService.replace(clinicId, doctorId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Schedule updated"));
    }
}
