package com.clinicq.appointment.identity.entity;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * One permission granted to one role at one clinic. CLINIC_ADMIN has no rows: it always has every permission.
 * Not a BaseEntity: the table has no id or created_at; the three columns together are the key.
 */
@Getter
@Entity
@Table(name = "clinic_role_permissions")
@IdClass(ClinicRolePermissionId.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClinicRolePermission {

    @Id
    @Column(name = "clinic_id", nullable = false)
    private Long clinicId;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 40)
    private Permission permission;

    public ClinicRolePermission(Long clinicId, Role role, Permission permission) {
        this.clinicId = Objects.requireNonNull(clinicId, "clinicId is required");
        this.role = Objects.requireNonNull(role, "role is required");
        this.permission = Objects.requireNonNull(permission, "permission is required");
        if (role == Role.CLINIC_ADMIN) {
            throw new IllegalArgumentException("CLINIC_ADMIN always has every permission and is not stored");
        }
        if (!permission.isGrantable()) {
            throw new IllegalArgumentException(permission + " is admin-only and can't be granted to " + role);
        }
    }
}