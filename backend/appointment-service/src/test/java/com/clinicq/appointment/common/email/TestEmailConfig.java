package com.clinicq.appointment.common.email;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Replaces real email delivery in integration tests with a CapturingEmailSender. */
@TestConfiguration
public class TestEmailConfig {

    @Bean
    @Primary
    public CapturingEmailSender capturingEmailSender() {
        return new CapturingEmailSender();
    }
}