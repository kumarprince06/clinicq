package com.clinicq.appointment.slot.repository;

import com.clinicq.appointment.slot.entity.Slot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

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

    // Bookable slots of one doctor starting in [from, to): available, released, not started yet
    @Query("""
        select s from Slot s
        where s.doctorId = :doctorId
          and s.startsAt >= :from and s.startsAt < :to
          and (s.status = com.clinicq.appointment.slot.enums.SlotStatus.AVAILABLE
          or (s.status = com.clinicq.appointment.slot.enums.SlotStatus.HELD and s.holdExpiresAt < :now))
          and s.releasedAt <= :now
          and s.startsAt > :now
        order by s.startsAt
        """)
    List<Slot> findBookable(@Param("doctorId") Long doctorId,
                            @Param("from") Instant from,
                            @Param("to") Instant to,
                            @Param("now") Instant now);
}
