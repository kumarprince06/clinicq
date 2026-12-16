package com.clinicq.appointment.identity.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import com.clinicq.appointment.identity.enums.TokenPurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/** A one-time link (invitation now, password reset later). Only the SHA-256 hash of the token is stored. */
@Getter
@Entity
@Table(name = "account_tokens")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountToken extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private  User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", length = 20, nullable = false)
    private TokenPurpose  purpose;

    @Column(name = "token_hash", length = 64, nullable = false)
    private String tokenHash;

    @Column(name = "expires_at",  nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;


    private AccountToken(User user, TokenPurpose purpose, String tokenHash, Instant expiresAt) {
        this.user = Objects.requireNonNull(user, "user is required");
        this.purpose = Objects.requireNonNull(purpose, "purpose is required");
        this.tokenHash = Objects.requireNonNull(tokenHash, "tokenHash is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
    }

    /** An invitation link that works until it is used or validFor has passed. */
    public static AccountToken invite(User user, String tokenHash, Instant now, Duration validFor) {
        return new AccountToken(user, TokenPurpose.INVITE, tokenHash, now.plus(validFor));
    }

    /** Not used yet and not expired. Opening the link doesn't count as use: only setting the password does. */
    public boolean isUsable(Instant now) {
        return usedAt == null && now.isBefore(expiresAt);
    }

    public void markUsed(Instant now) {
        this.usedAt = now;
    }


}
