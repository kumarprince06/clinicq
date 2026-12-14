package com.clinicq.appointment.identity.repository;

import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
