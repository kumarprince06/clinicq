package com.clinicq.appointment.doctor.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import com.clinicq.appointment.doctor.enums.Specialty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Getter
@Entity
@Table(name = "doctors")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Doctor extends BaseEntity {

    @Column(name = "clinic_id", nullable = false)
    private Long clinicId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 60)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(name = "specialty", nullable = false, length = 80)
    private Specialty specialty;

    @Column(name = "default_consult_minutes", nullable = false)
    private int defaultConsultMinutes = 10;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public Doctor(Long clinicId, String firstName, String lastName, Specialty specialty) {
        this.clinicId = Objects.requireNonNull(clinicId, "clinicId is required");
        this.firstName = firstName;
        this.lastName = lastName;
        this.specialty = specialty;
    }

    public void updateProfile(String firstName, String lastName, Specialty specialty) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.specialty = specialty;
    }

    public void changeConsultMinutes(int minutes) {
        if (minutes < 1 || minutes > 120) {
            throw new IllegalArgumentException("Consult minutes must be between 1 and 120");
        }
        this.defaultConsultMinutes = minutes;
    }

    public void linkUser(Long userId) {
        this.userId = userId;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }
}
