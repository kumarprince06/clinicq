package com.clinicq.appointment.booking.dto;

import com.clinicq.appointment.booking.entity.Appointment;
import com.clinicq.appointment.booking.enums.AppointmentStatus;
import com.clinicq.appointment.booking.enums.PaymentMode;

import java.time.Instant;

public record AppointmentResponse(
        Long id,
        Long clinicId,
        Long doctorId,
        Long slotId,
        Instant startsAt,
        AppointmentStatus status,
        PaymentMode paymentMode,
        Instant createdAt
) {
    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getClinicId(),
                appointment.getDoctorId(),
                appointment.getSlotId(),
                appointment.getStartsAt(),
                appointment.getStatus(),
                appointment.getPaymentMode(),
                appointment.getCreatedAt()
        );
    }
}
