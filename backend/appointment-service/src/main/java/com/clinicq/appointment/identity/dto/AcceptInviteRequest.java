package com.clinicq.appointment.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** From the "set your password" page: the token from the link, and the chosen password. */
public record AcceptInviteRequest(
        @NotBlank String token,
        @NotBlank @Size(min = 8, max = 72) String password
) {
}
