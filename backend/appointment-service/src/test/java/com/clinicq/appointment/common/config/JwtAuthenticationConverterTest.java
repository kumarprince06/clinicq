package com.clinicq.appointment.common.config;

import com.clinicq.appointment.common.security.JwtClaims;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationConverterTest {

    private final SecurityConfig securityConfig = new SecurityConfig();
    private final Instant now = Instant.parse("2026-12-16T07:00:00Z");

    @Test
    void clinicToken_permissionsBecomeAuthorities_withoutPrefix() {
        Jwt jwt = token()
                .claim(JwtClaims.CLINIC_ID, 7)
                .claim(JwtClaims.ROLE, "RECEPTIONIST")
                .claim(JwtClaims.PERMISSIONS, List.of("DOCTOR_READ", "LEAVE_CREATE"))
                .build();

        AbstractAuthenticationToken auth = securityConfig.jwtAuthenticationConverter().convert(jwt);

        assertThat(auth.getName()).isEqualTo("42");                          // from "sub"
        assertThat(permissionsOf(auth))
                .containsExactlyInAnyOrder("DOCTOR_READ", "LEAVE_CREATE");    // no SCOPE_, no ROLE_, no role
        assertThat(authorityNames(auth)).contains("FACTOR_BEARER");           // Spring Security 7: how they authenticated
    }

    @Test
    void accountToken_hasNoPermissions() {
        Jwt jwt = token().build();                                            // no clinic, no permissions

        AbstractAuthenticationToken auth = securityConfig.jwtAuthenticationConverter().convert(jwt);

        assertThat(permissionsOf(auth)).isEmpty();
    }

    // ---------- helpers ----------

    private Jwt.Builder token() {
        return Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject("42")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600));
    }

    /** Our permission authorities only: Spring Security 7 also adds a FACTOR_* authority per login method. */
    private static List<String> permissionsOf(AbstractAuthenticationToken auth) {
        return authorityNames(auth).stream().filter(name -> !name.startsWith("FACTOR_")).toList();
    }

    private static List<String> authorityNames(AbstractAuthenticationToken auth) {
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }
}