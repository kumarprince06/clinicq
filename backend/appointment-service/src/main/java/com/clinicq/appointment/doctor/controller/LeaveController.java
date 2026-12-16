package com.clinicq.appointment.doctor.controller;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.common.security.RequiresPermission;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.doctor.dto.CreateLeaveRequest;
import com.clinicq.appointment.doctor.dto.LeaveListResponse;
import com.clinicq.appointment.doctor.dto.LeaveResponse;
import com.clinicq.appointment.doctor.service.LeaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "Leaves", description = "A doctor's days off: add, list upcoming, cancel")
@RestController
@RequiredArgsConstructor
@RequestMapping("/clinics/{clinicId}/doctors/{doctorId}/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    @Operation(summary = "Add a leave",
            description = "Dates are inclusive. The leave can't end before today in the clinic's timezone "
                    + "and can't overlap another leave of the same doctor (both 422). Reason is optional, max 200.")
    @RequiresPermission(Permission.LEAVE_CREATE)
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
    @Operation(summary = "List upcoming leaves",
            description = "Leaves that haven't ended yet (future and ongoing), soonest first.")
    @RequiresPermission(Permission.LEAVE_READ)
    @GetMapping
    public ResponseEntity<ApiResponse<LeaveListResponse>> listUpcoming(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.listUpcoming(clinicId, doctorId)));
    }

    // 204 No Content: success, nothing to return, so no ApiResponse envelope
    @Operation(summary = "Cancel a leave",
            description = "Returns 204 with no body. Ongoing leaves can be cancelled; ended ones can't (422). "
                    + "Another doctor's leave id returns 404.")
    @RequiresPermission(Permission.LEAVE_CANCEL)
    @DeleteMapping("/{leaveId}")
    public ResponseEntity<Void> cancel(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @PathVariable Long leaveId) {
        leaveService.cancel(clinicId, doctorId, leaveId);
        return ResponseEntity.noContent().build();
    }

}
