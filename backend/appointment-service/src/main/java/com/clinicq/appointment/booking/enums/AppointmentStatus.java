package com.clinicq.appointment.booking.enums;

public enum AppointmentStatus {
    BOOKED,
    CHECKED_IN,
    COMPLETED,
    CANCELLED,
    NO_SHOW;

    /** Cancelled and no-show rows are history; every other status still uses the slot. */
    public boolean isLive() {
        return this != CANCELLED && this != NO_SHOW;
    }
}
