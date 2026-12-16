package com.clinicq.appointment.identity.entity;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.enums.Role;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Composite primary key of ClinicRolePermission: (clinic_id, role, permission). */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ClinicRolePermissionId implements Serializable {

    private Long clinicId;
    private Role role;
    private Permission permission;
}