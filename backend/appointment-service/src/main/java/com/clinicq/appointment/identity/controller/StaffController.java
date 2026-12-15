package com.clinicq.appointment.identity.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.identity.dto.ChangeRoleRequest;
import com.clinicq.appointment.identity.dto.StaffResponse;
import com.clinicq.appointment.identity.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Staffs", description = "List clinic staff, change their roles and remove them")
@RestController
@RequestMapping("/clinics/{clinicId}/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;

    @Operation(summary = "List the clinic's staff", description = "Sorted by name. INVITED = hasn't set a password yet.")
    @GetMapping
    public ResponseEntity<ApiResponse<List<StaffResponse>>> list(@PathVariable Long clinicId) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.list(clinicId), "Staff list"));
    }

    @Operation(summary = "Change a staff member's role", description = "The clinic's last admin can't be demoted (422).")
    @PutMapping("/{userId}/role")
    public ResponseEntity<ApiResponse<StaffResponse>> changeRole(@PathVariable Long clinicId, @PathVariable Long userId, @Valid @RequestBody ChangeRoleRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.changeRole(clinicId, userId, request), "Role updated"));
    }

    @Operation(summary = "Remove a staff member from the clinic", description = "Ends their membership; their account stays. The clinic's last admin can't be removed (422).")
    @DeleteMapping("/{userId}")
    public ResponseEntity<ApiResponse<StaffResponse>> remove(@PathVariable Long clinicId, @PathVariable Long userId) {
        staffService.remove(clinicId, userId);
        return ResponseEntity.noContent().build();

    }
}
