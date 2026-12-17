package com.clinicq.appointment.identity.dto;

import java.util.List;

/** GET role-permissions: every role, plus every permission that exists. */
public record ClinicPermissionsResponse(
    List<RolePermissionsResponse>  roles,
    List<PermissionOption> available
) {
}
