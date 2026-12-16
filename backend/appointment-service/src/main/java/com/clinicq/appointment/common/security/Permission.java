package com.clinicq.appointment.common.security;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * What a clinic staff member may do, as RESOURCE_ACTION. Endpoints check these, never roles (ADR-012).
 * phase    = when the endpoints that check it are built (A = now). Earlier permissions can be granted
 *            before then; they simply have no effect until their endpoints exist.
 * grantable = false means admin-only: it can never be given to DOCTOR or RECEPTIONIST
 *            (otherwise a receptionist could make themselves admin: privilege escalation).
 */
@Getter
@RequiredArgsConstructor
public enum Permission {

    // ---------- clinic ----------
    CLINIC_SETTINGS_READ("A", true),       // booking policy, internal settings
    CLINIC_SETTINGS_UPDATE("A", true),     // name, area, city, timezone, release time, booking window

    // ---------- doctors ----------
    DOCTOR_READ("A", true),                // staff view, including inactive doctors
    DOCTOR_CREATE("A", true),
    DOCTOR_UPDATE("A", true),              // profile, specialty, consult minutes
    DOCTOR_ACTIVATE("A", true),            // activate and deactivate

    // ---------- weekly schedules ----------
    SCHEDULE_READ("A", true),
    SCHEDULE_UPDATE("A", true),            // replace the week

    // ---------- leaves ----------
    LEAVE_READ("A", true),
    LEAVE_CREATE("A", true),
    LEAVE_CANCEL("A", true),

    // ---------- slots ----------
    SLOT_READ("A", true),                  // staff day view: booked, held and blocked slots too
    SLOT_BLOCK("D", true),                 // block slots when a doctor becomes unavailable

    // ---------- appointments ----------
    APPOINTMENT_READ("B", true),
    APPOINTMENT_CREATE("B", true),         // book for a patient at the front desk
    APPOINTMENT_UPDATE("B", true),         // reschedule, change payment mode
    APPOINTMENT_CANCEL("B", true),

    // ---------- patients ----------
    PATIENT_READ("B", true),               // contact details of this clinic's patients

    // ---------- live queue ----------
    QUEUE_READ("C", true),
    QUEUE_CHECK_IN("C", true),
    QUEUE_WALK_IN("C", true),
    QUEUE_CALL_NEXT("C", true),
    QUEUE_PRIORITY("C", true),             // mark elderly or urgent patients
    QUEUE_NO_SHOW("C", true),
    QUEUE_DOCTOR_DELAY("C", true),         // "doctor running 30 minutes late"

    // ---------- doctor unavailability ----------
    UNAVAILABILITY_CONFIRM("D", true),     // confirm impact: cancel affected bookings, notify patients

    // ---------- notifications (WhatsApp for appointments; email for account emails) ----------
    NOTIFICATION_READ("D", true),          // delivery status: sent, delivered, read, failed
    NOTIFICATION_SEND("D", true),          // send a message to the clinic's patients manually
    NOTIFICATION_SETTINGS_UPDATE("D", true), // reminder timing, which messages are on

    // ---------- waitlist ----------
    WAITLIST_READ("E", true),
    WAITLIST_UPDATE("E", true),            // remove entries, re-offer a slot

    // ---------- reports ----------
    REPORT_READ("F", true),                // no-show rates, waiting times, utilisation

    // ---------- AI ----------
    FAQ_READ("G", true),
    FAQ_UPDATE("G", true),                 // clinic information the FAQ assistant answers from

    // ---------- staff (admin-only changes) ----------
    STAFF_READ("A", true),                 // list the clinic's staff
    STAFF_CREATE("A", false),              // add staff, resend invitations
    STAFF_UPDATE_ROLE("A", false),         // change someone's role at this clinic
    STAFF_DELETE("A", false),              // remove someone from this clinic

    // ---------- permissions (admin-only changes) ----------
    PERMISSION_READ("A", true),
    PERMISSION_UPDATE("A", false);

    /** Release-plan phase whose endpoints check this permission. */
    private final String phase;

    /** False = admin-only: can't be granted to DOCTOR or RECEPTIONIST. */
    private final boolean grantable;
}
