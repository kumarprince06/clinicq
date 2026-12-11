package com.clinicq.appointment.clinic.repository;

import com.clinicq.appointment.clinic.entity.Clinic;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClinicRepository extends JpaRepository<Clinic, Long> {

    Page<Clinic> findByCityIgnoreCaseAndAreaIgnoreCase(String city, String area, Pageable pageable);

    Page<Clinic> findByCityIgnoreCase(String city,  Pageable pageable);
    Page<Clinic> findByAreaIgnoreCase(String area, Pageable pageable);
}
