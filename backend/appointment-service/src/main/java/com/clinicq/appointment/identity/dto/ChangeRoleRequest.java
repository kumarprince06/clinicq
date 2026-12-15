package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.identity.enums.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(
        @NotNull Role role
) {
}
