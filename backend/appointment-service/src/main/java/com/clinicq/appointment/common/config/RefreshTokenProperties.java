package com.clinicq.appointment.common.config;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** clinicq.refresh-token.* settings (ADR-013). */
@Validated
@ConfigurationProperties(prefix = "clinicq.refresh-token")
public record RefreshTokenProperties(
        @NotNull Duration ttl
) {
}
