# ADR-015: Patient booking flow: hold, confirm, cancel

| Field | Value |
| --- | --- |
| Status | Accepted |
| Date | 2026-12-18 |
| Related | ADR-003 (slot locking), ADR-008 (waitlist), ADR-012 (accounts) |

## Context

Phase B lets patients book released slots themselves (PRD F3). Slots for a date open at a fixed time and popular doctors sell out in seconds, often on slow mobile networks with retries. ADR-003 already decides how one slot is claimed safely (an atomic conditional update plus a partial unique index). What is still open: who a patient is, the steps from choosing a slot to an appointment, what happens on retries, how one person is stopped from grabbing many slots, how money is handled, and when a booking can be cancelled. The project must cost nothing to run.

## Options considered

1. **Book in one step** (`POST /appointments` with a slot id). Simple, but the slot is gone the moment someone taps it, with no time to read the details, and a slow confirm screen loses races.
2. **Hold, then confirm.** The slot is held for 5 minutes while the patient checks the details; confirming turns the hold into an appointment. The race happens once, on the hold.
3. **A queue in front of release time** (virtual waiting room). Fairest under huge bursts, but a separate system to build and run, too much for a small clinic.

For retries: trust clients not to resend, versus an `Idempotency-Key` stored with the response. For per-person limits: rate limiting only, versus rate limiting plus booking rules in the domain.

## Decision

Option 2, with idempotency keys, rate limits and booking rules.

- **Who books:** any logged-in user with an account token (patients have no clinic membership; ADR-012). Staff booking for a patient at the front desk is `APPOINTMENT_CREATE` and comes with the queue.
- **Hold:** `POST /clinics/{clinicId}/holds { slotId }`. One conditional update (ADR-003): the slot must be released and `AVAILABLE`, or `HELD` with an expired hold. It becomes `HELD` with `held_by` and `hold_expires_at = now + 5 minutes`. 0 rows updated → `409 Slot unavailable`. Holding a second slot releases the patient's previous hold, so one person holds at most one slot at a time.
- **Confirm:** `POST /clinics/{clinicId}/appointments { slotId }`. In one transaction: check the hold is the caller's and not expired, create the appointment (`BOOKED`, `source = BOOKING`, `payment_mode = PAY_AT_CLINIC`) and set the slot to `BOOKED`. The partial unique index on `appointments(slot_id)` for live statuses is the last safety net.
- **Release a hold:** `DELETE /clinics/{clinicId}/holds/{slotId}` (only your own). A scheduled job also returns expired holds to `AVAILABLE` every minute, so listings stay accurate; holds are checked by time anyway, so the job is for display, not correctness.
- **Booking rules:** at most one live appointment per patient per doctor per day (`422`), and at most 3 upcoming live appointments per patient across all clinics (`422`). These stop one account from hoarding slots, which rate limits alone can't.
- **Cancel:** the patient can cancel until 2 hours before the slot starts (`DELETE /clinics/{clinicId}/appointments/{id}`). The appointment becomes `CANCELLED` (kept as history) and the slot returns to `AVAILABLE`. From Phase E, a freed slot is offered to the waitlist instead (ADR-008).
- **Idempotency:** `Idempotency-Key` (8–64 characters) is required on holds and confirms. The first response is stored per user and key for 24 hours; the same key and body return it again; the same key with a different body is `422`. A double tap or a mobile retry never creates a second appointment or a confusing error.
- **Rate limits:** hold and confirm are limited per user (10 a minute) and per IP (60 a minute) with Bucket4j token buckets in memory. A refused request gets `429` with `Retry-After`. In memory means per instance; when there are several instances (Phase F), the buckets move to Redis, which ADR-006 already adds.
- **Payment:** pay at the clinic only. Online payment needs a payment provider and money handling, which the project's zero-cost rule and scope don't allow now. `payment_mode` keeps the door open.
- **My appointments:** `GET /me/appointments` lists the patient's upcoming and past appointments across clinics.

## Consequences

- Positive: the race is fought once, on a single short `UPDATE`, and the database enforces "one live appointment per slot" twice.
- Positive: retries are safe, and one account can't hold or book many slots.
- Negative: a slot held and abandoned is unavailable for up to 5 minutes. Accepted: it returns automatically, and holding a new slot releases the old one.
- Negative: in-memory rate limits reset on restart and aren't shared between instances. Accepted until Phase F.
- Follow-up: Flyway V5 (slot hold columns, `appointments`, `idempotency_keys`; the migration plan in db-design.md shifts by one because V4 became refresh tokens). ADR-003 moves to Accepted once its race test (1,000 concurrent holds, exactly one success) passes against PostgreSQL in Testcontainers. Patient screens: find a clinic, pick a doctor and slot, a 5-minute countdown while confirming, my appointments.
