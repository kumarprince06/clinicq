package com.clinicq.appointment.common.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;

/**
 * Sends email over SMTP (Brevo's relay by default, ADR-012). Active only when clinicq.email.provider=smtp.
 * The SMTP login and key come from environment variables and are never committed.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "clinicq.email.provider", havingValue = "smtp")
public class SmtpEmailSender implements  EmailSender {

    private final JavaMailSender mailSender;
    private  String fromAddress;
    private  String fromName;

    public SmtpEmailSender(JavaMailSender mailSender,
                           @Value("${spring.mail.username:}") String username,
                           @Value("${spring.mail.password:}") String password,
                           @Value("${clinicq.email.from-address}") String fromAddress,
                           @Value("${clinicq.email.from-name}") String fromName) {
        // Fail at startup, not on the first invitation
        if (username.isBlank() || password.isBlank() || fromAddress.isBlank()) {
            throw new IllegalStateException(
                    "clinicq.email.provider=smtp needs SMTP_USERNAME, SMTP_PASSWORD and MAIL_FROM to be set");
        }
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.fromName = fromName;            // setFrom(address, name) shows "ClinicQ <address>"
    }

    @Override
    public void send(EmailMessage message) {
        MimeMessage mime = mailSender.createMimeMessage();
        try {
            boolean hasHtml = message.html() != null;
            MimeMessageHelper helper = new MimeMessageHelper(mime, hasHtml, "UTF-8");
            helper.setFrom(fromAddress, fromName);
            helper.setTo(message.to());
            helper.setSubject(message.subject());
            if (hasHtml) {
                helper.setText(message.body(), message.html());   // plain text + HTML (multipart/alternative)
            } else {
                helper.setText(message.body());
            }
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new MailPreparationException("Could not build the email", e);
        }

        mailSender.send(mime);
        log.info("Email sent via SMTP to {} ({})", message.to(), message.subject());
    }
}
