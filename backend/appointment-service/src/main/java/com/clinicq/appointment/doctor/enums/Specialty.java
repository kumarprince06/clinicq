package com.clinicq.appointment.doctor.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor

public enum Specialty {
    GENERAL_PHYSICIAN("General Physician"),
    PEDIATRICS("Pediatrics"),
    GYNECOLOGY("Gynecology"),
    DERMATOLOGY("Dermatology"),
    ORTHOPEDICS("Orthopedics"),
    ENT("ENT"),
    OPHTHALMOLOGY("Ophthalmology"),
    DENTISTRY("Dentistry"),
    CARDIOLOGY("Cardiology"),
    PSYCHIATRY("Psychiatry"),
    NEUROLOGY("Neurology"),
    GASTROENTEROLOGY("Gastroenterology"),
    PULMONOLOGY("Pulmonology"),
    ENDOCRINOLOGY("Endocrinology"),
    UROLOGY("Urology");

    private final String displayName;
}
