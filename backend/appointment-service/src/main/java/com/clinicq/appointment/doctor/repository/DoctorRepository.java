package com.clinicq.appointment.doctor.repository;

import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.enums.Specialty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByIdAndClinicId(Long id, Long clinicId);

    Page<Doctor> findByClinicIdAndActive(Long clinicId, boolean active, Pageable pageable);

    Page<Doctor> findByClinicIdAndSpecialtyAndActive(Long clinicId, Specialty specialty, boolean active, Pageable pageable);

    List<Doctor> findByClinicIdAndActiveTrue(Long clinicId);
}
