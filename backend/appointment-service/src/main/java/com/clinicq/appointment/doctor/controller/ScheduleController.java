package com.clinicq.appointment.doctor.controller;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.common.security.RequiresPermission;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.doctor.dto.ScheduleResponse;
import com.clinicq.appointment.doctor.dto.UpdateScheduleRequest;
import com.clinicq.appointment.doctor.service.ScheduleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Schedules", description = "A doctor's weekly working hours")
@RestController
@RequestMapping("/clinics/{clinicId}/doctors/{doctorId}/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @Operation(summary = "Get a doctor's weekly schedule",
            description = "Blocks sorted Monday to Sunday, then by start time. Times use HH:mm.")
    @RequiresPermission(Permission.SCHEDULE_READ)
    @GetMapping
    public ResponseEntity<ApiResponse<ScheduleResponse>> get(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.ok(scheduleService.get(clinicId, doctorId)));
    }

    // Replaces the whole week (200, not 201: nothing new is created as a resource)
    @Operation(summary = "Replace a doctor's weekly schedule",
            description = "Sends the whole week; an empty list clears it. Blocks on the same day can't overlap "
                    + "(touching is allowed), and each block must divide into whole slots of slotMinutes (5-120). "
                    + "Rule violations return 422 and leave the old week unchanged. At most 50 blocks.")
    @RequiresPermission(Permission.SCHEDULE_UPDATE)
    @PutMapping
    public ResponseEntity<ApiResponse<ScheduleResponse>> replace(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @Valid @RequestBody UpdateScheduleRequest request) {
        ScheduleResponse updated = scheduleService.replace(clinicId, doctorId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Schedule updated"));
    }
}
