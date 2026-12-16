package com.clinicq.appointment.common.email;

import java.util.Objects;

/** A plain-text email. Kept minimal: who, subject, body. */
public record EmailMessage(
        String to,
        String subject,
        String body
) {

    public EmailMessage {
        Objects.requireNonNull(to, "to is required");
        Objects.requireNonNull(subject, "subject is required");
        Objects.requireNonNull(body, "body is required");
    }
}
