package com.clinicq.appointment.clinic.dto;

import com.clinicq.appointment.clinic.entity.Clinic;

import java.time.Instant;
import java.time.LocalTime;

public record ClinicResponse(
        Long id,
        String name,
        String area,
        String city,
        String timezone,
        LocalTime releaseTime,
        int bookingWindowDays,
        Instant createdAt
) {

    public static ClinicResponse from(Clinic clinic) {
        return new ClinicResponse(
                clinic.getId(),
                clinic.getName(),
                clinic.getArea(),
                clinic.getCity(),
                clinic.getTimezone(),
                clinic.getReleaseTime(),
                clinic.getBookingWindowDays(),
                clinic.getCreatedAt()
        );
    }
}
