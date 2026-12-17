package com.clinicq.appointment.doctor.dto;

import com.clinicq.appointment.doctor.enums.Specialty;

public record SpecialtyOption(
        String code,
        String name
) {
    public static SpecialtyOption from(Specialty specialty) {
        return new SpecialtyOption(specialty.name(), specialty.getDisplayName());
    }
}
