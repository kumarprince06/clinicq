package com.clinicq.appointment.identity.controller;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.common.security.RequiresPermission;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.identity.dto.AddStaffRequest;
import com.clinicq.appointment.identity.dto.ChangeRoleRequest;
import com.clinicq.appointment.identity.dto.StaffResponse;
import com.clinicq.appointment.identity.service.InvitationService;
import com.clinicq.appointment.identity.service.StaffService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Staff", description = "List clinic staff, change their roles and remove them")
@RestController
@RequestMapping("/clinics/{clinicId}/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;
    private final InvitationService invitationService;

    @Operation(summary = "List the clinic's staff", description = "Sorted by name. INVITED = hasn't set a password yet.")
    @RequiresPermission(Permission.STAFF_READ)
    @GetMapping
    public ResponseEntity<ApiResponse<List<StaffResponse>>> list(@PathVariable Long clinicId) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.list(clinicId), "Staff list"));
    }

    @Operation(summary = "Change a staff member's role", description = "The clinic's last admin can't be demoted (422).")
    @RequiresPermission(Permission.STAFF_UPDATE_ROLE)
    @PutMapping("/{userId}/role")
    public ResponseEntity<ApiResponse<StaffResponse>> changeRole(@PathVariable Long clinicId, @PathVariable Long userId, @Valid @RequestBody ChangeRoleRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.changeRole(clinicId, userId, request), "Role updated"));
    }

    @Operation(summary = "Remove a staff member from the clinic", description = "Ends their membership; their account stays. The clinic's last admin can't be removed (422).")
    @RequiresPermission(Permission.STAFF_DELETE)
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> remove(@PathVariable Long clinicId, @PathVariable Long userId) {
        staffService.remove(clinicId, userId);
        return ResponseEntity.noContent().build();

    }


    @Operation(summary = "Add a staff member by email",
            description = "New person: invited account + invitation email (link valid 72 hours). "
                    + "Existing account: added to the clinic + a notice email. Already on this clinic's staff: 422.")
    @RequiresPermission(Permission.STAFF_CREATE)
    @PostMapping
    public ResponseEntity<ApiResponse<StaffResponse>> add(@PathVariable Long clinicId,
                                                          @Valid @RequestBody AddStaffRequest request) {
        StaffResponse added = invitationService.addStaff(clinicId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(added, "Staff member added"));
    }

    @Operation(summary = "Resend an invitation", description = "A new link; the previous one stops working. 422 if already accepted.")
    @RequiresPermission(Permission.STAFF_CREATE)
    @PostMapping("/{userId}/resend-invite")
    public ResponseEntity<Void> resendInvitation(@PathVariable Long clinicId, @PathVariable Long userId) {
        invitationService.resendInvitation(clinicId, userId);
        return ResponseEntity.noContent().build();
    }
}
