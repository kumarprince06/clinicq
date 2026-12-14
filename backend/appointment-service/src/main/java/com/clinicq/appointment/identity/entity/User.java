package com.clinicq.appointment.identity.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Column(name = "email", unique = true, nullable = false, length = 160)
    private String email;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Column(name = "failed_logins", nullable = false)
    private int failedLogins;

    @Column(name = "locked_until")
    private Instant lockedUntil;


    private User(String firstName, String lastName, String email, String phone, String passwordHash) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = normalizeEmail(email);
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.failedLogins = 0;
    }

    /** Self-registration (a patient, or the first admin at clinic signup): has a password straight away. */
    public static User register(String firstName, String lastName, String email, String phone,
                                String passwordHash) {
        Objects.requireNonNull(passwordHash, "passwordHash is required for registration");
        return new User(firstName, lastName, email, phone, passwordHash);
    }

    /** Invited staff: no password until they accept the invitation, so they can't log in yet. */
    public static User invited(String firstName, String lastName, String email, String phone) {
        return new User(firstName, lastName, email, phone, null);
    }

    /** False for an invited person who hasn't set a password yet. */
    public boolean canLogIn() {
        return passwordHash != null;
    }

    public void updateProfile(String firstName, String lastName, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
    }

    public void changePassword(String newPasswordHash) {

        this.passwordHash = Objects.requireNonNull(newPasswordHash, "newPasswordHash is required");
    }

    /** True while a lock from too many failed logins is still running. */
    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** One more wrong password. At the limit: lock for a while and start counting again from 0. */
    public void recordFailedLogin(Instant now, int maxAttempts, Duration lockFor) {
        failedLogins++;
        if (failedLogins >= maxAttempts) {
            lockedUntil = now.plus(lockFor);
            failedLogins = 0;
        }
    }

    /** Correct password: forget earlier failures and any expired lock. */
    public void recordSuccessfulLogin() {
        failedLogins = 0;
        lockedUntil = null;
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
