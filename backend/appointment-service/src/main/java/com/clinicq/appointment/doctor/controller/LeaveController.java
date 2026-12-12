package com.clinicq.appointment.doctor.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.doctor.dto.CreateLeaveRequest;
import com.clinicq.appointment.doctor.dto.LeaveListResponse;
import com.clinicq.appointment.doctor.dto.LeaveResponse;
import com.clinicq.appointment.doctor.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/clinics/{clinicId}/doctors/{doctorId}/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    @PostMapping
    public ResponseEntity<ApiResponse<LeaveResponse>> create(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @Valid @RequestBody CreateLeaveRequest request
    ){
        LeaveResponse leaveResponse = leaveService.create(clinicId, doctorId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(leaveResponse, "Leave added"));
    }

    // Upcoming = not ended yet (future + ongoing), soonest first
    @GetMapping
    public ResponseEntity<ApiResponse<LeaveListResponse>> listUpcoming(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.listUpcoming(clinicId, doctorId)));
    }

    // 204 No Content: success, nothing to return, so no ApiResponse envelope
    @DeleteMapping("/{leaveId}")
    public ResponseEntity<Void> cancel(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @PathVariable Long leaveId) {
        leaveService.cancel(clinicId, doctorId, leaveId);
        return ResponseEntity.noContent().build();
    }

}
