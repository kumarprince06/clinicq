package com.clinicq.appointment.booking.entity;

import com.clinicq.appointment.booking.enums.AppointmentSource;
import com.clinicq.appointment.booking.enums.AppointmentStatus;
import com.clinicq.appointment.booking.enums.PaymentMode;
import com.clinicq.appointment.common.entity.BaseEntity;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.slot.entity.Slot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "appointments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment extends BaseEntity {

    /** The patient may cancel a BOOKED appointment until 2 hours before it starts. */
    public static final Duration CANCEL_CUTOFF = Duration.ofHours(2);

    @Column(name = "clinic_id", nullable = false, updatable = false)
    private Long clinicId;

    @Column(name = "doctor_id", nullable = false, updatable = false)
    private Long doctorId;

    @Column(name = "slot_id", nullable = false, updatable = false)
    private Long slotId;

    @Column(name = "patient_id", nullable = false, updatable = false)
    private Long patientId;

    @Column(name = "starts_at", nullable = false, updatable = false)
    private Instant startsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AppointmentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private AppointmentSource source;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", nullable = false, length = 14, updatable = false)
    private PaymentMode paymentMode;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    /** A patient's own booking of a slot they held. */
    public static Appointment book(Slot slot, long patientId) {
        Appointment appointment = new Appointment();
        appointment.clinicId = slot.getClinicId();
        appointment.doctorId = slot.getDoctorId();
        appointment.slotId = slot.getId();
        appointment.patientId = patientId;
        appointment.startsAt = slot.getStartsAt();
        appointment.status = AppointmentStatus.BOOKED;
        appointment.source = AppointmentSource.BOOKING;
        appointment.paymentMode = PaymentMode.PAY_AT_CLINIC;
        return appointment;
    }

    /** Returns false if it was already cancelled (cancelling twice is not an error). */
    public boolean cancel(Instant now) {
        if (status == AppointmentStatus.CANCELLED) {
            return false;
        }
        if (status != AppointmentStatus.BOOKED) {
            throw new BusinessException("This appointment can't be cancelled any more.");
        }
        if (now.isAfter(startsAt.minus(CANCEL_CUTOFF))) {
            throw new BusinessException("Appointments can be cancelled until 2 hours before they start. Please call the clinic.");
        }
        status = AppointmentStatus.CANCELLED;
        cancelledAt = now;
        return true;
    }
}