package com.clinicq.appointment.booking.repository;

import com.clinicq.appointment.booking.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Live appointments of this patient with this doctor that start in [from, to): the "1 per doctor per day" rule. */
    @Query("""
            select count(a) from Appointment a
             where a.patientId = :patientId and a.doctorId = :doctorId
               and a.startsAt >= :from and a.startsAt < :to
               and a.status not in (com.clinicq.appointment.booking.enums.AppointmentStatus.CANCELLED,
                                    com.clinicq.appointment.booking.enums.AppointmentStatus.NO_SHOW)
            """)
    long countLiveWithDoctorBetween(@Param("patientId") Long patientId, @Param("doctorId") Long doctorId,
                                    @Param("from") Instant from, @Param("to") Instant to);

    /** Live appointments still ahead, across every clinic: the "3 upcoming" rule. */
    @Query("""
            select count(a) from Appointment a
             where a.patientId = :patientId and a.startsAt > :now
               and a.status not in (com.clinicq.appointment.booking.enums.AppointmentStatus.CANCELLED,
                                    com.clinicq.appointment.booking.enums.AppointmentStatus.NO_SHOW)
            """)
    long countUpcomingLive(@Param("patientId") Long patientId, @Param("now") Instant now);
}
