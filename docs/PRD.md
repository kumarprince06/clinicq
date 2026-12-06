# ClinicQ: Product Requirements (PRD)

| Field | Value |
| --- | --- |
| Author | Prince Kumar Sharma |
| Status | Draft v0.1 |
| Last updated | 2026-12-06 |

Statements marked *(hypothesis)* have not yet been confirmed with real users. They are updated after the interviews in [user-research.md](user-research.md).

## 1. Problem statement

Patients visiting small clinics and hospital OPDs in India usually cannot see how long they will wait. Many arrive early and sit for an hour or more in crowded waiting rooms, losing a large part of their day for a short consultation *(hypothesis)*. Clinics manage appointments with paper registers and phone calls, which causes double-booked slots, constant "how long will it take?" questions and wasted doctor time when patients don't show up *(hypothesis)*. ClinicQ gives patients a reliable booking and a live view of the queue, and gives clinics a simple way to run it.

**Evidence:** to be added from user research (target: 3–5 interviews by 10 Dec 2026).

## 2. Users

| User | Goal | Main pain today |
| --- | --- | --- |
| Patient | See the doctor without wasting hours | No idea of the real waiting time; must wait in person *(hypothesis)* |
| Doctor | See patients on time, with fewer gaps | No-shows leave idle time; queue order is unclear *(hypothesis)* |
| Clinic admin / receptionist | Run the day smoothly | Manual registers, double bookings, repeated "how long?" questions *(hypothesis)* |

## 3. Goals and non-goals

**Goals (MVP)**
- A patient can find a doctor and book a slot in under 1 minute.
- A patient always knows their queue position and expected wait.
- A slot can never be double-booked, even when many patients book at the same moment or retry on a slow network.
- A clinic admin can set up a doctor's weekly schedule and leaves without help.

**Non-goals (not in MVP)**
- Video consultations, prescriptions, medical records or lab reports
- Insurance claims
- Native mobile apps (the MVP is an API, with Swagger UI for demos)
- Multiple languages
- Real payment processing (a mock gateway stands in)

## 4. User stories

Format: *As a <user>, I want <action> so that <benefit>.*

| ID | Story | Priority |
| --- | --- | --- |
| US-01 | As a patient, I want to search doctors by specialty, area and date so that I can find an available slot. | Must |
| US-02 | As a patient, I want to book a slot so that I don't have to queue on arrival. | Must |
| US-03 | As a walk-in patient, I want to take a digital token so that I know my place without standing in line. | Must |
| US-04 | As a patient, I want to see my live queue position and expected wait so that I can arrive just before my turn. | Must |
| US-05 | As a patient, I want an alert when I'm 3 patients away so that I don't miss my turn. | Should |
| US-06 | As a doctor, I want to call the next patient with one action so that the queue moves without the receptionist. | Must |
| US-07 | As a clinic admin, I want to manage doctors' schedules and leaves so that only real slots are bookable. | Must |
| US-08 | As a clinic admin, I want no-shows marked automatically so that their slots can be reused. | Should |
| US-09 | As a patient, I want to pay the consultation fee online, with a pay-at-clinic fallback, so that payment never blocks my booking. | Could |

**Acceptance criteria for US-02 (booking)**
- Given a free slot, when I hold it, then it is reserved for me for 5 minutes until I confirm.
- Given two patients try to book the same slot at the same moment, exactly one succeeds and the other is shown other free slots.
- Given I tap "book" twice on a slow network, only one appointment is created.

**Acceptance criteria for US-04 (live queue)**
- Given I have a booking or token for today, when I open my queue view, then I see my position and an expected wait in minutes.
- Given the doctor calls the next patient, then my position updates within a few seconds without refreshing.

## 5. Functional requirements

**Search**
- FR-01: Search doctors by specialty, area and date, with pagination.
- FR-02: List a doctor's available slots for a date.

**Booking**
- FR-03: Hold a slot for 5 minutes; release it automatically if not confirmed.
- FR-04: Confirm a held slot; the request requires an `Idempotency-Key` header.
- FR-05: Cancel an appointment until a configurable cut-off before the slot.

**Queue**
- FR-06: Issue walk-in tokens per doctor per day, with no duplicate numbers.
- FR-07: Show each patient's position and expected wait, based on the doctor's average consultation time.
- FR-08: Let the doctor call the next patient; push the update to waiting patients.
- FR-09: Mark a booked patient as a no-show 15 minutes after their slot and release the slot.

**Notifications**
- FR-10: Send a booking confirmation, a reminder 1 hour before, and a "3 patients away" alert.

**Administration**
- FR-11: Add doctors; set weekly schedules and slot length; block leaves and holidays.

**Accounts and security**
- FR-12: Register and log in; roles PATIENT, DOCTOR and CLINIC_ADMIN.
- FR-13: Patients see only their own appointments; doctors see only their own queue.

## 6. Non-functional requirements

| Area | Requirement |
| --- | --- |
| Correctness | Zero double bookings under concurrent requests, proven by automated concurrency tests and a load test |
| Performance | Target: p95 latency under 300 ms for the booking API at 500 concurrent users (measured with k6) |
| Real-time | Queue updates reach waiting patients within 5 seconds |
| Availability | If the payment service is down, booking still works with pay-at-clinic |
| Security | Passwords hashed with BCrypt; JWT authentication; role-based access; rate limiting on booking |
| Privacy | Store only name, contact details and appointment data; no medical records; no personal data in logs |
| Maintainability | Every schema change as a Flyway migration; integration tests against real PostgreSQL |

## 7. Success measures

For a pilot clinic, once the MVP is live:
- Average time a patient spends in the waiting room goes down.
- Share of no-show slots that get reused goes up.
- Fewer "how long will it take?" questions at the front desk.
- Time to book a slot stays under 1 minute.

Baseline numbers will come from the user research.

## 8. Release plan

| Phase | Scope | Target |
| --- | --- | --- |
| MVP | Search, booking with holds, walk-in tokens, live queue, auth, admin schedules | End of December 2026 |
| v1.1 | Alerts via Kafka, payments with fallback, no-show automation, caching, rate limiting, deployment | First week of January 2027 |

## 9. Open questions

- What share of patients at a typical clinic are walk-ins rather than pre-booked?
- Do patients prefer SMS, WhatsApp or app notifications?
- How do clinics handle emergency patients who must jump the queue?
- Should a patient be allowed to book more than one slot per day with the same doctor?
