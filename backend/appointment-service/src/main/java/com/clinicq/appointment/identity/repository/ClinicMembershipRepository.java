package com.clinicq.appointment.identity.repository;

import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.enums.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClinicMembershipRepository extends JpaRepository<ClinicMembership, Long> {

    // Login: "which clinics can this person pick?"
    List<ClinicMembership> findByUserId(Long userId);

    // Select-clinic and remove-staff: this person's job at this clinic
    Optional<ClinicMembership> findByUserIdAndClinicId(Long userId, Long clinicId);

    // Adding staff: "already works here" → reject the duplicate
    boolean existsByUserIdAndClinicId(Long userId, Long clinicId);

    // Staff list of a clinic
    List<ClinicMembership> findByClinicId(Long clinicId);

    // Last-admin rule: never let a clinic drop to zero admins
    long countByClinicIdAndRole(Long clinicId, Role role);

    @Query("select m from ClinicMembership m join fetch m.user u " +
            "where m.clinicId = :clinicId order by u.lastName, u.firstName")
    List<ClinicMembership> findStaffWithUsers(@Param("clinicId") Long clinicId);

    /**
     * Locks these rows until the transaction ends (SELECT ... FOR UPDATE), so two requests
     * can't both pass the last-admin check at the same moment.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from ClinicMembership m where m.clinicId = :clinicId and m.role = :role")
    List<ClinicMembership> lockByClinicIdAndRole(@Param("clinicId") Long clinicId, @Param("role") Role role);
}
