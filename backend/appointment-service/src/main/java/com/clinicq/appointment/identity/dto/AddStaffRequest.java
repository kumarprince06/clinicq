package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.identity.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** An admin adds someone to the clinic's staff. No password: the person sets their own. */
public record AddStaffRequest(
        @NotBlank @Size(max = 60) String firstName,
        @NotBlank @Size(max = 60) String lastName,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$",
                message = "must be in international format, e.g: +919876543210") String phone,
        @NotNull Role role
) {
}
