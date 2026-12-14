package com.clinicq.appointment.slot.enums;

public enum SlotStatus {

    AVAILABLE,   // bookable once released
    HELD,        // Phase B: held for 5 minutes while the patient confirms
    BOOKED,      // Phase B: has a live appointment
    OFFERED,     // Phase E: offered to waitlisted patients
    BLOCKED      // Phase D: doctor unavailable (leave added after generation)

}
