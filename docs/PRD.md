# ClinicQ: Product Requirements

| Field | Value |
| --- | --- |
| Author | Prince Kumar Sharma |
| Version | 0.2 |
| Last updated | 2026-12-10 |

## 1. Problem

Patients visiting clinics and hospital OPDs usually cannot see how long they will wait, so many arrive early and sit for an hour or more. When the doctor runs late, nobody tells the patients who are still waiting or on their way. Slots freed by cancellations and no-shows go unused, even though other patients want them. Popular doctors' slots open at a fixed time and disappear within seconds, often to repeated clicks or scripts.

## 2. Users

| User | Goal |
| --- | --- |
| Patient | See the doctor without wasting hours; know exactly when to arrive |
| Doctor | Keep the queue moving; fewer idle gaps from no-shows |
| Clinic admin / receptionist | Set schedules, manage walk-ins and priority patients, fewer "how long?" questions |

## 3. Goals and non-goals

**Goals**
- A patient always sees their queue position and an expected wait that corrects itself during the day.
- A freed slot is offered to waitlisted patients within a minute and claimed fairly.
- No slot is ever double-booked, even under a burst of concurrent requests at release time.
- One deployment serves many clinics, with each clinic's data isolated.

**Non-goals**
- Video consultations, prescriptions, medical records, insurance
- Native mobile apps (API first; a web client comes later)
- Real payment processing (a mock gateway stands in)

## 4. Headline features

### F1. Self-correcting live queue
- Expected wait uses the doctor's actual consultation times today (rolling average), seeded with the doctor's default consultation length.
- The doctor can report a delay; every waiting patient's ETA is recalculated and they are alerted.
- Booked and walk-in patients share one queue. A receptionist can mark a patient as priority (elderly, urgent); priority moves them ahead by a bounded amount so others are never skipped indefinitely.
- Positions update in real time.

### F2. Waitlist auto-fill
- A patient can join a waitlist for a doctor, a date and a time window.
- When a slot is freed (cancellation or no-show), it is offered to the first 3 matching patients; the first to claim it within 2 minutes books it.
- A booked patient who hasn't checked in 15 minutes after their slot starts is marked a no-show, and their slot is offered to the waitlist.

### F3. Fair booking at release time
- Each clinic releases slots for a future date at a fixed time (e.g. 08:00 for the date 7 days ahead).
- A slot is held for 5 minutes while the patient confirms; holds are atomic.
- Booking requests are idempotent and rate-limited per user and per IP.

## 5. User stories

| ID | Story | Priority |
| --- | --- | --- |
| US-01 | As a patient, I want to find doctors by clinic, specialty and date so that I can see free slots. | Must |
| US-02 | As a patient, I want to hold and book a slot so that it is mine even when many people book at once. | Must |
| US-03 | As a patient, I want a double tap on a slow network to create only one booking. | Must |
| US-04 | As a patient, I want to check in or take a walk-in token so that I join the doctor's queue. | Must |
| US-05 | As a patient, I want to see my live position and expected wait so that I arrive just in time. | Must |
| US-06 | As a doctor, I want to call the next patient with one action. | Must |
| US-07 | As a doctor, I want to report that I'm running late so that waiting patients are told. | Must |
| US-08 | As a receptionist, I want to mark a patient as priority without letting others wait forever. | Should |
| US-09 | As a patient, I want to join a waitlist and be offered a freed slot. | Must |
| US-10 | As a patient, I want to claim an offered slot, and only one of the people offered it should get it. | Must |
| US-11 | As a clinic admin, I want no-shows detected automatically so that their slots are reused. | Must |
| US-12 | As a clinic admin, I want to manage doctors, weekly schedules, leaves and the daily slot release time. | Must |
| US-13 | As a patient, I want reminders and "your turn is near" alerts. | Should |
| US-14 | As a clinic admin, I want today's average wait and no-show rate. | Could |

**Acceptance criteria (examples)**
- US-02: given 500 patients request the same slot within one second, exactly one booking exists afterwards.
- US-05: given the doctor's last three consultations took 12 minutes each, a patient with 4 people ahead sees roughly 48 minutes, not 4 × the default slot length.
- US-10: given an offer to 3 patients, when two claim at the same moment, one gets the slot and the other sees "already taken".

## 6. Non-functional requirements

| Area | Target |
| --- | --- |
| Correctness | Zero double bookings under concurrent load, proven by tests and a k6 load test |
| Performance | p95 under 300 ms for hold and booking at 500 concurrent users |
| Real-time | Queue updates reach connected patients within 3 seconds |
| Availability | Booking works when the payment service is down (pay at clinic) |
| Security | BCrypt passwords, JWT auth, role checks, clinic isolation, rate limits |
| Privacy | No medical records; no personal data in logs or events |
| Operability | Correlation IDs in logs, Prometheus metrics, health checks |

## 7. Success measures

- Average time patients spend in the waiting room
- Share of freed slots refilled from the waitlist
- No-show rate
- Error-free booking under load

## 8. Release plan

| Phase | Scope |
| --- | --- |
| A | Foundations: multi-module build, clinic-scoped schema, schedules and slots, auth |
| B | Fair booking (F3) |
| C | Live queue (F1) |
| D | Events and notifications |
| E | Waitlist auto-fill (F2) |
| F | Metrics, load tests, Docker, CI, deployment |