package com.clinicq.appointment.booking.dto;

import com.clinicq.appointment.booking.enums.AppointmentStatus;
import com.clinicq.appointment.booking.enums.PaymentMode;

import java.time.Instant;

/**
 * One row of "my appointments": with the clinic and doctor names, so the app needs no extra calls.
 */
public record MyAppointmentResponse(
        Long id,
        Long clinicId,
        String clinicName,
        Long doctorId,
        String doctorFirstName,
        String doctorLastName,
        Instant startsAt,
        AppointmentStatus status,
        PaymentMode paymentMode
) {
}