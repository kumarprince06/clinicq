package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.enums.Role;

import java.util.List;

/** One role's permissions at a clinic. CLINIC_ADMIN always has all of them and isn't editable. */
public record RolePermissionsResponse(
        Role role,
        boolean editable,
        List<Permission> permissions
) {
}
