package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.common.security.Permission;

/** A permission the frontend can show; grantable = false means admin-only (never a checkbox for others). */
public record PermissionOption(
        Permission permission,
        boolean grantable
) {
}
