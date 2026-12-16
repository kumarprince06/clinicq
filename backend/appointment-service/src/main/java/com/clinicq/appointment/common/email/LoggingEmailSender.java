package com.clinicq.appointment.common.email;


import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "clinicq.email.provider", havingValue = "log", matchIfMissing = true)
public class LoggingEmailSender implements EmailSender {

    @Override
    public void send(EmailMessage message) {
        log.info("""
                        ---------- EMAIL (not sent: clinicq.email.provider=log) ----------
                                       To:      {}
                                       Subject: {}
                        
                                       {}
                                       ------------------------------------------------------------------""",
                message.to(), message.subject(), message.body()
        );
    }
}
