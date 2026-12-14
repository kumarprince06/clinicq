package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.common.config.JwtProperties;
import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.enums.Permission;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;

/** Issues signed JWTs. Nothing secret goes in a token: anyone can read the payload. */
@Service
@RequiredArgsConstructor
public class TokenService {

    public static final String ISSUER = "clinicq";
    public static final String CLAIM_CLINIC_ID = "clinic_id";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_PERMISSIONS = "permissions";

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public record IssuedToken(String value, Instant expiresAt) { }

    /** After login, before a clinic is picked: identifies the person only (enough to book as a patient). */
    public IssuedToken accountToken(User user) {
        return issue(baseClaims(user).build());
    }

    /** After a clinic is picked: this clinic only, with the role and its permissions. */
    public IssuedToken clinicToken(User user, ClinicMembership membership, Collection<Permission> permissions) {
        List<String> permissionNames = permissions.stream().map(Enum::name).sorted().toList();
        JwtClaimsSet claims = baseClaims(user)
                .claim(CLAIM_CLINIC_ID, membership.getClinicId())
                .claim(CLAIM_ROLE, membership.getRole().name())
                .claim(CLAIM_PERMISSIONS, permissionNames)
                .build();
        return issue(claims);
    }

    private JwtClaimsSet.Builder baseClaims(User user) {
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        return JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId()))          // "sub" = who the token is about
                .issuedAt(now)
                .expiresAt(now.plus(jwtProperties.ttl()));
    }

    private IssuedToken issue(JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(value, claims.getExpiresAt());
    }


}
