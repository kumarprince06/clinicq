package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.common.config.RefreshTokenProperties;
import com.clinicq.appointment.common.exception.InvalidCredentialsException;
import com.clinicq.appointment.common.security.SecureTokens;
import com.clinicq.appointment.identity.entity.RefreshToken;
import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Refresh tokens (ADR-013): one family per login, rotated on every use.
 * A used or revoked token presented again means a copy exists, so the whole family is revoked.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefreshTokenService {

    public static final String LOG_IN_AGAIN = "Your login has expired. Please log in again.";

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenProperties properties;
    private final Clock clock;

    /** A new login: a new family. Returns the raw token (for the cookie); only its hash is stored. */
    @Transactional
    public String startLogin(User user, Long clinicId) {
        return issue(user, UUID.randomUUID(), clinicId);
    }

    /**
     * Uses a refresh token up and returns it, so the caller can issue the next one in the same family.
     * Unknown or expired → 401. Already used or revoked → the whole family is revoked first, then 401.
     */
    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public RefreshToken use(String rawToken) {
        Instant now = clock.instant();
        RefreshToken token = refreshTokenRepository.lockByTokenHash(SecureTokens.sha256Token(rawToken))
                .orElseThrow(() -> new InvalidCredentialsException(LOG_IN_AGAIN));

        if (token.isSpent()) {
            refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
            log.warn("Refresh token reused: login {} of user {} revoked", token.getFamilyId(), token.getUser().getId());
            throw new InvalidCredentialsException(LOG_IN_AGAIN);
        }
        if (!token.isUsable(now)) {
            throw new InvalidCredentialsException(LOG_IN_AGAIN);           // expired: just old, not theft
        }
        token.markUsed(now);
        return token;
    }

    /** The next token of the same login, after a successful refresh. clinicId may change (e.g. staff removed). */
    @Transactional
    public String continueLogin(RefreshToken previous, Long clinicId) {
        return issue(previous.getUser(), previous.getFamilyId(), clinicId);
    }

    /** Logout: every token of this login stops working. Unknown tokens are ignored, so logout always succeeds. */
    @Transactional
    public void endLogin(String rawToken) {
        refreshTokenRepository.findByTokenHash(SecureTokens.sha256Token(rawToken))
                .ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    private String issue(User user, UUID familyId, Long clinicId) {
        String rawToken = SecureTokens.newToken();
        refreshTokenRepository.save(RefreshToken.issue(
                user, familyId, clinicId, SecureTokens.sha256Token(rawToken), clock.instant(), properties.ttl()));
        return rawToken;
    }
}
