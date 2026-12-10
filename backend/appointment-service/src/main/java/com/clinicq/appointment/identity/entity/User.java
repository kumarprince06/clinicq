package com.clinicq.appointment.identity.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import com.clinicq.appointment.identity.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Locale;
import java.util.Objects;

@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Column(name = "first_name", nullable = false, length = 60)
    private String  firstName;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Column(name = "email", unique = true, nullable = false, length = 160)
    private String email;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;


    @Column(name = "clinic_id")
    private Long clinicId;

    private User(String firstName, String lastName, String email, String phone,
                 String passwordHash, Role role, Long clinicId) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = normalizeEmail(email);
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.role = role;
        this.clinicId = clinicId;
    }

    /** A patient is platform-wide: no clinic. */
    public static User patient(String firstName, String lastName, String email,
                               String phone, String passwordHash) {
        return new User(firstName, lastName, email, phone, passwordHash, Role.PATIENT, null);
    }

    /** Staff (doctor, receptionist, clinic admin) always belong to one clinic. */
    public static User staff(String firstName, String lastName, String email, String phone,
                             String passwordHash, Role role, Long clinicId) {
        if (role == Role.PATIENT) {
            throw new IllegalArgumentException("Use User.patient(...) for patients");
        }
        Objects.requireNonNull(clinicId, "Staff must belong to a clinic");
        return new User(firstName, lastName, email, phone, passwordHash, role, clinicId);
    }

    public void updateProfile(String firstName, String lastName, String phone) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    private static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
