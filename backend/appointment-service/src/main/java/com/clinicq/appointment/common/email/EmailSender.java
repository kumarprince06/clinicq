package com.clinicq.appointment.common.email;

/** How emails leave the app. Dev and tests log them; production calls Brevo's HTTP API. */
public interface EmailSender {
    void send(EmailMessage message);
}
