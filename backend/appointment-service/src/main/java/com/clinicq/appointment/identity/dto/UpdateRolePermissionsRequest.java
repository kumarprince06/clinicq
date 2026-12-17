package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.common.security.Permission;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

/** PUT role-permissions/{role}: the complete new set (replaces the old one). */
public record UpdateRolePermissionsRequest(
        @NotNull Set<@NotNull Permission> permissions
        ) {
}
