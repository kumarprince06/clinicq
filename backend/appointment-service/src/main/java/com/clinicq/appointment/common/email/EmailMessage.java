package com.clinicq.appointment.common.email;

import java.util.Objects;

/** A plain-text email. Kept minimal: who, subject, body. */
public record EmailMessage(String to, String subject, String body, String html) {

    public EmailMessage {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(body, "body");      // the plain-text version is always required
    }                                              // html is optional

    public EmailMessage(String to, String subject, String body) {
        this(to, subject, body, null);
    }
}
