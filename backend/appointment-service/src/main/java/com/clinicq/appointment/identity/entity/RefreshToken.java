package com.clinicq.appointment.identity.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(name = "refresh_tokens")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "family_id", nullable = false)
    private UUID familyId;

    @Column(name = "clinic_id")
    private Long clinicId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    private RefreshToken(User user, UUID familyId, Long clinicId, String tokenHash, Instant expiresAt) {
        this.user = Objects.requireNonNull(user, "user is required");
        this.familyId = Objects.requireNonNull(familyId, "familyId is required");
        this.clinicId = clinicId;
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
    }

    public static RefreshToken issue(User user, UUID familyId, Long clinicId, String tokenHash,
                                     Instant now, Duration validFor) {
        return new RefreshToken(user, familyId, clinicId, tokenHash, now.plus(validFor));
    }

    /** Not exchanged yet, not revoked, not expired. */
    public boolean isUsable(Instant now) {
        return usedAt == null && revokedAt == null && now.isBefore(expiresAt);
    }

    /** Exchanged once already, or revoked: presenting it again means someone has a copy. */
    public boolean isSpent() {
        return usedAt != null || revokedAt != null;
    }

    public void markUsed(Instant now) {
        this.usedAt = now;
    }

}
