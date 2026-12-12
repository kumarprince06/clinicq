package com.clinicq.appointment.identity.enums;

public enum  Role {

    PATIENT,        // books appointments; not tied to a clinic
    DOCTOR,         // runs own queue and consultations
    RECEPTIONIST,   // front desk: check-in, walk-ins, call next, no-shows, add/cancel doctor leaves
    CLINIC_ADMIN    // manages doctors, weekly schedules, leaves, clinic settings
}