package com.clinicq.appointment.common.email;

/** Published inside a transaction; the email is sent only if that transaction commits. */
public record EmailRequestedEvent(EmailMessage message) {
}
