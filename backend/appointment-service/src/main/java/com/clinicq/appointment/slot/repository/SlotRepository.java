package com.clinicq.appointment.slot.repository;

import com.clinicq.appointment.slot.entity.Slot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    // Idempotent insert: returns 1 if inserted, 0 if this doctor already has a slot at startsAt
    @Modifying
    @Query(value = """
            INSERT INTO slots (clinic_id, doctor_id, starts_at, ends_at, status, released_at)
            VALUES (:clinicId, :doctorId, :startsAt, :endsAt, :status, :releasedAt)
            ON CONFLICT (doctor_id, starts_at) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("clinicId") Long clinicId,
                       @Param("doctorId") Long doctorId,
                       @Param("startsAt") Instant startsAt,
                       @Param("endsAt") Instant endsAt,
                       @Param("status") String status,
                       @Param("releasedAt") Instant releasedAt);
}
