package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.dto.ClinicPermissionsResponse;
import com.clinicq.appointment.identity.dto.PermissionOption;
import com.clinicq.appointment.identity.dto.RolePermissionsResponse;
import com.clinicq.appointment.identity.entity.ClinicRolePermission;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.repository.ClinicRolePermissionRepository;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What DOCTOR and RECEPTIONIST may do at a clinic (ADR-012). CLINIC_ADMIN always has everything.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RolePermissionService {

    static final String ADMIN_NOT_EDITABLE =
            "CLINIC_ADMIN always has every permission and can't be edited.";

    private final ClinicRolePermissionRepository clinicRolePermissionRepository;

    public ClinicPermissionsResponse get(Long clinicId) {

        Map<Role, Set<Permission>> granted = new EnumMap<>(Role.class);

        for (Role role : Role.values()) {
            granted.put(role, EnumSet.noneOf(Permission.class));
        }

        granted.put(Role.CLINIC_ADMIN, EnumSet.allOf(Permission.class));

        for (ClinicRolePermission clinicRolePermission : clinicRolePermissionRepository.findAll()) {
            granted.get(clinicRolePermission.getRole()).add(clinicRolePermission.getPermission());
        }

        List<RolePermissionsResponse> roles = Arrays.stream(Role.values())
                .map(role -> toResponse(role, granted.get(role)))
                .toList();

        List<PermissionOption> permissions = Arrays.stream(Permission.values())
                .map(permission -> new PermissionOption(permission, permission.isGrantable()))
                .toList();

        return new ClinicPermissionsResponse(roles, permissions);

    }

    /**
     * Replaces the role's whole set. Takes effect at each person's next token (login or clinic selection).
     */
    @Transactional
    public RolePermissionsResponse replace(Long clinicId, Role role, @NotNull Set<@NotNull Permission> permissions) {

        if (role == Role.CLINIC_ADMIN) {
            throw new BusinessException(ADMIN_NOT_EDITABLE);
        }

        List<String> adminOnly = permissions.stream()
                .filter(permission -> !permission.isGrantable())
                .map(Enum::name)
                .sorted()
                .toList();

        if (!adminOnly.isEmpty()) {
            throw new BusinessException(
                    "These permissions are admin-only and can't be granted: " + String.join(", ", adminOnly));
        }

        clinicRolePermissionRepository.deleteByClinicIdAndRole((clinicId), role);
        clinicRolePermissionRepository.saveAll(permissions.stream()
                .map(permission -> new ClinicRolePermission(clinicId, role, permission))
                .toList());

        Set<Permission> saved = permissions.isEmpty() ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(permissions);

        return toResponse(role, saved);

    }


    private static RolePermissionsResponse toResponse(Role role, Set<Permission> permissions) {
        return new RolePermissionsResponse(role, role != Role.CLINIC_ADMIN, List.copyOf(permissions));
    }


}
