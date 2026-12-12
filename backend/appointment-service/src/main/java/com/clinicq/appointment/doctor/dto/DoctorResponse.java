package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.enums.Specialty;

import java.time.Instant;

public record DoctorResponse(
        Long id,
        Long clinicId,
        String firstName,
        String lastName,
        Specialty specialty,
        String specialtyName,
        int defaultConsultMinutes,
        boolean active,
        Instant createdAt
) {
    public static DoctorResponse from(Doctor doctor){
        return  new DoctorResponse(
                doctor.getId(),
                doctor.getClinicId(),
                doctor.getFirstName(),
                doctor.getLastName(),
                doctor.getSpecialty(),
                doctor.getSpecialty().getDisplayName(),
                doctor.getDefaultConsultMinutes(),
                doctor.isActive(),
                doctor.getCreatedAt()
        );
    }
}
