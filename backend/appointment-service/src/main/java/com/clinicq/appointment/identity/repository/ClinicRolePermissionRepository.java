package com.clinicq.appointment.identity.repository;

import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.entity.ClinicRolePermission;
import com.clinicq.appointment.identity.entity.ClinicRolePermissionId;
import com.clinicq.appointment.identity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

// Second type parameter = the KEY type, here the composite key class
public interface ClinicRolePermissionRepository extends JpaRepository<ClinicRolePermission, ClinicRolePermissionId> {

    // Select-clinic: just the permission values of one role at one clinic (no entities needed)
    @Query("select p.permission from ClinicRolePermission p where p.clinicId = :clinicId and p.role = :role")
    Set<Permission> findPermissions(@Param("clinicId") Long clinicId, @Param("role") Role role);

    // GET role-permissions: every row of a clinic
    List<ClinicRolePermission> findByClinicId(Long clinicId);

    // PUT role-permissions: replace a role's set = bulk delete, then insert the new rows
    @Modifying
    @Query("delete from ClinicRolePermission p where p.clinicId = :clinicId and p.role = :role")
    void deleteByClinicIdAndRole(@Param("clinicId") Long clinicId, @Param("role") Role role);
}