package com.clinicq.appointment.identity.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import com.clinicq.appointment.identity.enums.Role;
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

import java.util.Objects;

/** A person's job at one clinic (ADR-012). A doctor at three clinics has three memberships. */
@Getter
@Entity
@Table(name = "clinic_memberships")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClinicMembership extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY,  optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "clinic_id", nullable = false)
    private Long clinicId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    public ClinicMembership(User user, Long clinicId, Role role) {
        this.user = Objects.requireNonNull(user, "user is required");
        this.clinicId = Objects.requireNonNull(clinicId, "clinicId is required");
        this.role = Objects.requireNonNull(role, "role is required");
    }

    /** The last-admin rule is checked by the service: it needs to count the clinic's other admins. */
    public void changeRole(Role newRole) {
        this.role = Objects.requireNonNull(newRole, "role is required");
    }

    public boolean isAdmin() {
        return role == Role.CLINIC_ADMIN;
    }

    public boolean belongsTo(Long clinicId) {
        return this.clinicId.equals(clinicId);
    }

}
