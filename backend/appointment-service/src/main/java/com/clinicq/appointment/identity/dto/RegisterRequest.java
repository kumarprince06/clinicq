package com.clinicq.appointment.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 60) String firstName,
        @NotBlank @Size(max = 60) String lastName,
        @NotBlank @Size(max = 160) @Email String email,
        @NotBlank @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$",
                message = "must be in international format, e.g: +919876543210") String phone,
        @NotBlank @Size(min = 8, max = 72) String password
) {
}
