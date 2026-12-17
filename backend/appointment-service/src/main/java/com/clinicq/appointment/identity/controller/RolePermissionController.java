package com.clinicq.appointment.identity.controller;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.common.security.RequiresPermission;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.identity.dto.ClinicPermissionsResponse;
import com.clinicq.appointment.identity.dto.RolePermissionsResponse;
import com.clinicq.appointment.identity.dto.UpdateRolePermissionsRequest;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.service.RolePermissionService;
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

@Tag(name = "Role permissions", description = "What doctors and receptionists may do at a clinic")
@RestController
@RequestMapping("/clinics/{clinicId}/role-permissions")
@RequiredArgsConstructor
public class RolePermissionController {

    private final RolePermissionService rolePermissionService;

    @Operation(summary = "Permissions of each role",
            description = "Every role with its permissions (CLINIC_ADMIN always has all and isn't editable), "
                    + "plus every permission, with admin-only ones marked grantable=false.")
    @RequiresPermission(Permission.PERMISSION_READ)
    @GetMapping
    public ResponseEntity<ApiResponse<ClinicPermissionsResponse>> get(@PathVariable Long clinicId) {
        return ResponseEntity.ok(ApiResponse.ok(rolePermissionService.get(clinicId)));
    }

    @Operation(summary = "Replace a role's permissions",
            description = "DOCTOR or RECEPTIONIST only. The list replaces the old set; an empty list removes all. "
                    + "Admin-only permissions or CLINIC_ADMIN return 422. Staff get the change at their next "
                    + "login or clinic selection.")
    @RequiresPermission(Permission.PERMISSION_UPDATE)
    @PutMapping("/{role}")
    public ResponseEntity<ApiResponse<RolePermissionsResponse>> replace(
            @PathVariable Long clinicId,
            @PathVariable Role role,
            @Valid @RequestBody UpdateRolePermissionsRequest request) {

        RolePermissionsResponse updated = rolePermissionService.replace(clinicId, role, request.permissions());
        return ResponseEntity.ok(ApiResponse.ok(updated,
                "Permissions updated. Staff get them at their next login or clinic selection."));
    }
}