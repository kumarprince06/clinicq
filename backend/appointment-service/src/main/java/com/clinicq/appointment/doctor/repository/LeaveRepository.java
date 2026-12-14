package com.clinicq.appointment.doctor.repository;

import com.clinicq.appointment.doctor.entity.Leave;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveRepository extends JpaRepository<Leave, Long> {
    // Upcoming = not ended yet (future + ongoing), soonest first
    List<Leave> findByDoctorIdAndToDateGreaterThanEqualOrderByFromDateAsc(Long doctorId, LocalDate today);

    // Any existing leave with existing.fromDate <= newTo AND existing.toDate >= newFrom
    boolean existsByDoctorIdAndFromDateLessThanEqualAndToDateGreaterThanEqual(
            Long doctorId, LocalDate newTo, LocalDate newFrom);

    // DELETE lookup, scoped to the doctor
    Optional<Leave> findByIdAndDoctorId(Long id, Long doctorId);

    // Leaves overlapping [from, to]: existing.from <= to AND existing.to >= from (pass "to" first)
    List<Leave> findByDoctorIdAndFromDateLessThanEqualAndToDateGreaterThanEqual(
            Long doctorId, LocalDate to, LocalDate from);
}
