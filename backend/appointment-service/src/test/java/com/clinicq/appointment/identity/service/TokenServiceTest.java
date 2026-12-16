package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.common.config.JwtConfig;
import com.clinicq.appointment.common.config.JwtProperties;
import com.clinicq.appointment.common.security.JwtClaims;
import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceTest {

    private static final JwtProperties PROPERTIES =
//            new JwtProperties("FfMWnJaSRvD6ezGSNUUHD4+0Y5L4el983vhx8fYHgXy4al0Renr9V/JGbdahIN3A", Duration.ofHours(1));
                new JwtProperties("test-secret-for-integration-tests-only-0123456789", Duration.ofHours(1));


    private final JwtConfig config = new JwtConfig();
    private final SecretKey key = config.jwtSecretKey(PROPERTIES);
    private final JwtDecoder decoder = config.jwtDecoder(key);

    private TokenService serviceAt(Instant now) {
        return new TokenService(config.jwtEncoder(key), PROPERTIES, Clock.fixed(now, ZoneOffset.UTC));
    }

    private User userWithId(long id) {
        User user = User.register("Asha", "Rao", "asha@example.com", "+919800000000", "{bcrypt}hash");
        ReflectionTestUtils.setField(user, "id", id);   // no database here, so set the id by hand
        return user;
    }

    @Test
    void accountToken_identifiesTheUserOnly() {
        TokenService.IssuedToken token = serviceAt(Instant.now()).accountToken(userWithId(7));

        Jwt jwt = decoder.decode(token.value());

        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("clinicq");
        assertThat(jwt.hasClaim(JwtClaims.CLINIC_ID)).isFalse();
    }

    @Test
    void clinicToken_carriesClinicRoleAndPermissions() {
        User user = userWithId(7);
        ClinicMembership membership = new ClinicMembership(user, 3L, Role.RECEPTIONIST);

        TokenService.IssuedToken token = serviceAt(Instant.now())
                .clinicToken(user, membership, List.of(Permission.LEAVE_CREATE, Permission.LEAVE_READ));
        Jwt jwt = decoder.decode(token.value());

        assertThat(jwt.getClaim(JwtClaims.CLINIC_ID).toString()).isEqualTo("3");
        assertThat(jwt.getClaimAsString(JwtClaims.ROLE)).isEqualTo("RECEPTIONIST");
        assertThat(jwt.getClaimAsStringList(JwtClaims.PERMISSIONS))
                .containsExactly("LEAVE_CREATE", "LEAVE_READ");
    }

    @Test
    void tamperedToken_isRejected() {
        String token = serviceAt(Instant.now()).accountToken(userWithId(7)).value();

        // Swap the payload for one claiming to be user 1, keeping the original signature
        String[] parts = token.split("\\.");
        String fakePayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"1\",\"iss\":\"clinicq\",\"exp\":4102444800}".getBytes());
        String forged = parts[0] + "." + fakePayload + "." + parts[2];

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredToken_isRejected() {
        // Issued 2 hours ago with a 1-hour lifetime: expired (beyond the decoder's 60s skew)
        String token = serviceAt(Instant.now().minus(Duration.ofHours(2))).accountToken(userWithId(7)).value();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        JwtProperties otherSecret = new JwtProperties("a-completely-different-secret-9876543210", Duration.ofHours(1));
        SecretKey otherKey = config.jwtSecretKey(otherSecret);
        TokenService attacker = new TokenService(config.jwtEncoder(otherKey), otherSecret, Clock.systemUTC());

        String token = attacker.accountToken(userWithId(1)).value();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }
}