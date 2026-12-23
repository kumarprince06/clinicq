package com.clinicq.appointment.slot.repository;

import com.clinicq.appointment.slot.entity.Slot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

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


    /**
     * ADR-003: claim the slot in ONE statement. Returns 1 if this patient now holds it, 0 if not
     * (taken, not released, started, doctor inactive, or another clinic's slot).
     * Two requests at once: PostgreSQL makes the second wait for the first's row lock, then re-checks
     * the WHERE against the new row, so only one can match.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE slots AS s
               SET status = 'HELD', held_by = :patientId, hold_expires_at = :expiresAt
             WHERE s.id = :slotId
               AND s.clinic_id = :clinicId
               AND s.released_at <= :now
               AND s.starts_at > :now
               AND (s.status = 'AVAILABLE' OR (s.status = 'HELD' AND s.hold_expires_at < :now))
               AND EXISTS (SELECT 1 FROM doctors d WHERE d.id = s.doctor_id AND d.active)
            """, nativeQuery = true)
    int tryHold(@Param("slotId") Long slotId,
                @Param("clinicId") Long clinicId,
                @Param("patientId") Long patientId,
                @Param("now") Instant now,
                @Param("expiresAt") Instant expiresAt);

    /** ADR-015: one hold per patient. Frees every other slot this patient holds. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE slots SET status = 'AVAILABLE', held_by = NULL, hold_expires_at = NULL
             WHERE held_by = :patientId AND status = 'HELD' AND id <> :keepSlotId
            """, nativeQuery = true)
    int releaseOtherHolds(@Param("patientId") Long patientId, @Param("keepSlotId") Long keepSlotId);

    /** Frees one slot, only if this patient holds it. Returns 0 when there's nothing of theirs to free. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE slots SET status = 'AVAILABLE', held_by = NULL, hold_expires_at = NULL
             WHERE id = :slotId AND clinic_id = :clinicId AND held_by = :patientId AND status = 'HELD'
            """, nativeQuery = true)
    int releaseHold(@Param("slotId") Long slotId, @Param("clinicId") Long clinicId, @Param("patientId") Long patientId);

    /** Whether the slot's doctor takes bookings: used only to explain a failed hold. */
    @Query(value = "SELECT d.active FROM slots s JOIN doctors d ON d.id = s.doctor_id WHERE s.id = :slotId",
            nativeQuery = true)
    Optional<Boolean> isDoctorActive(@Param("slotId") Long slotId);

    /**
     * Confirm: HELD by this patient and the hold still running → BOOKED. Returns 0 if the hold expired,
     * belongs to someone else, or was never there.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE slots SET status = 'BOOKED', held_by = NULL, hold_expires_at = NULL
             WHERE id = :slotId AND clinic_id = :clinicId
               AND status = 'HELD' AND held_by = :patientId AND hold_expires_at > :now
            """, nativeQuery = true)
    int markBooked(@Param("slotId") Long slotId, @Param("clinicId") Long clinicId,
                   @Param("patientId") Long patientId, @Param("now") Instant now);

    /** After a cancel: the slot can be booked again (Phase E: offered to the waitlist instead). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE slots SET status = 'AVAILABLE' WHERE id = :slotId AND status = 'BOOKED'",
            nativeQuery = true)
    int freeBooked(@Param("slotId") Long slotId);

    /** Housekeeping: expired holds back to AVAILABLE, so listings and counts stay tidy. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE slots SET status = 'AVAILABLE', held_by = NULL, hold_expires_at = NULL
             WHERE status = 'HELD' AND hold_expires_at < :now
            """, nativeQuery = true)
    int releaseExpiredHolds(@Param("now") Instant now);
}
