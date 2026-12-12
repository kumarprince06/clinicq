package com.clinicq.appointment.doctor.repository;

import com.clinicq.appointment.doctor.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
    List<Schedule> findByDoctorId(Long doctorId);

    /**
     * Bulk delete: one DELETE statement that runs immediately.
     * A derived delete would load each row and delete it at flush time, after the new
     * rows are inserted, breaking the unique (doctor_id, day_of_week, start_time) constraint.
     */
    @Modifying
    @Query("delete from Schedule s where s.doctor.id = :doctorId")
    void deleteByDoctorId(@Param("doctorId") Long doctorId);
}
