package com.clinicq.appointment.common.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailEventListener {

    private final EmailSender emailSender;

    /**
     * Runs only after the publishing transaction commits; a rollback discards the event, so no email
     * ever points at data that was never saved. A delivery failure is logged, never thrown: the data is
     * already committed, and the admin can resend the invitation.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEmailRequested(EmailRequestedEvent event) {
        try {
            emailSender.send(event.message());
        } catch (RuntimeException e) {
            log.error("Email to {} failed: {}", event.message().to(), e.getMessage(), e);
        }
    }
}
