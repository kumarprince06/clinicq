# ADR-009: Cancel, notify and prioritise rebooking when a doctor becomes unavailable

| Field | Value |
| --- | --- |
| Status | Proposed |
| Date | 2026-12-12 |

## Context

Doctors take sudden leave (illness, emergencies) after patients have already booked. If the system only blocks future slots, booked patients turn up to a closed clinic. The decision must work in emergencies, keep data consistent, and be fair to the affected patients.

## Options considered

1. **Reject the leave while bookings exist.** Safe data, but fails exactly in emergencies; staff must cancel by hand.
2. **Keep the bookings.** No work for the system; patients arrive for a doctor who isn't there.
3. **Cancel and notify, with priority rebooking.** Patients are told at once and get first claim on new slots.
4. **Move patients to another time automatically.** Convenient, but changes a patient's plans without consent.

## Decision

Option 3. The admin first sees the number of affected bookings (`GET .../leaves/impact`). On confirm, one transaction saves the leave, moves affected slots to `BLOCKED`, marks appointments `CANCELLED_BY_CLINIC` and writes one outbox event per patient. Affected patients get a 2-hour priority window to claim the earliest equivalent slots, reusing the slot-offer mechanism (ADR-008); a doctor of the same specialty may be suggested, with the patient's consent. The doctor feature publishes a `DoctorLeaveAdded` domain event and the booking feature reacts, so doctors never depend on appointments.

## Consequences

- Positive: works in emergencies; data never shows a leave alongside "booked" appointments; patients are informed and treated fairly.
- Positive: concurrent bookings are safe because booking is a conditional update on `status = 'FREE'`, which fails once the slot is `BLOCKED`.
- Negative: a confirmed leave can cancel many appointments at once, so the impact preview is required before confirming.
- Follow-up: implement in Phase D once slots, appointments and the outbox exist; apply the same flow when schedule hours are removed.