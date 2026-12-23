package com.clinicq.appointment.slot.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import com.clinicq.appointment.slot.enums.SlotStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Getter
@Entity
@Table(name = "slots")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Slot extends BaseEntity {


    @Column(name = "clinic_id", nullable = false)
    private Long clinicId;

    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @Column(name = "starts_At",  nullable = false)
    Instant startsAt;

    @Column(name = "ends_At",  nullable = false)
    Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SlotStatus status;

    // Patients can see and book the slot only from this moment (clinic release time)
    @Column(name = "released_at", nullable = false)
    Instant releasedAt;

    // While HELD: who holds it and until when. Set and cleared only by SlotRepository's conditional updates.
    @Column(name = "held_by")
    private Long heldBy;

    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    public Slot(Long clinicId, Long doctorId, Instant startsAt, Instant endsAt, Instant releasedAt) {
        this.clinicId = Objects.requireNonNull(clinicId, "clinicId is required");
        this.doctorId = Objects.requireNonNull(doctorId, "doctorId is required");
        this.startsAt = Objects.requireNonNull(startsAt, "startsAt is required");
        this.endsAt = Objects.requireNonNull(endsAt, "endsAt is required");
        this.releasedAt = Objects.requireNonNull(releasedAt, "releasedAt is required");
        if (!startsAt.isBefore(endsAt)) {
            throw new IllegalArgumentException("startsAt must be before endsAt");
        }
        this.status = SlotStatus.AVAILABLE;   // every new slot starts bookable (once released)
    }

    /** True once the clinic's release time for this slot has passed. */
    public boolean isReleased(Instant now) {
        return !now.isBefore(releasedAt);
    }

    /** A slot someone can take right now: free, or held but the hold has run out. */
    public boolean isTakeable(Instant now) {
        return status == SlotStatus.AVAILABLE
                || (status == SlotStatus.HELD && holdExpiresAt != null && holdExpiresAt.isBefore(now));
    }
}
