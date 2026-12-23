package com.clinicq.appointment.booking.entity;

import com.clinicq.appointment.booking.enums.AppointmentSource;
import com.clinicq.appointment.booking.enums.AppointmentStatus;
import com.clinicq.appointment.booking.enums.PaymentMode;
import com.clinicq.appointment.common.entity.BaseEntity;
import com.clinicq.appointment.slot.entity.Slot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "appointments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Appointment extends BaseEntity {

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
}