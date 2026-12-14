# ClinicQ: Product Requirements

| Field | Value |
| --- | --- |
| Author | Prince Kumar Sharma |
| Version | 0.5 |
| Last updated | 2026-12-14 |

## 1. Problem

Patients visiting clinics and hospital OPDs usually cannot see how long they will wait, so many arrive early and sit for an hour or more. When the doctor runs late, nobody tells the patients who are still waiting or on their way. Slots freed by cancellations and no-shows go unused, even though other patients want them. Popular doctors' slots open at a fixed time and disappear within seconds, often to repeated clicks or scripts.

## 2. Users

| User | Goal |
| --- | --- |
| Patient | See the doctor without wasting hours; know exactly when to arrive |
| Doctor | Keep the queue moving; fewer idle gaps from no-shows |
| Clinic admin | Manage doctors and weekly schedules, set the slot release time and booking window |
| Receptionist | Check patients in, manage walk-ins and priority patients, add doctor leaves at short notice, fewer "how long?" questions |

One account per person. Staff roles are held per clinic: a doctor can work at several clinics, with a different role at each, and picks the clinic to work in after logging in. Any account can book appointments as a patient.

## 3. Goals and non-goals

**Goals**
- A patient always sees their queue position and an expected wait that corrects itself during the day.
- A freed slot is offered to waitlisted patients within a minute and claimed fairly.
- No slot is ever double-booked, even under a burst of concurrent requests at release time.
- One deployment serves many clinics, with each clinic's data isolated.

**Non-goals**
- Video consultations, writing prescriptions, medical records, insurance (sharing prescriptions and reports with patients is a possible later phase; see the release plan)
- Native mobile apps (API first; a web client comes later)
- Real payment processing (a mock gateway stands in)
- SMS and email appointment notifications (appointment updates are WhatsApp-only, see F5; account emails such as staff invitations are sent by email, see F7)
- AI diagnosis, treatment or medication advice (AI only routes, answers clinic questions and helps book; see F6)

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

### F4. Handling a doctor's sudden unavailability
- When an admin adds a leave or removes schedule hours, they first see how many booked appointments are affected.
- On confirm, one transaction saves the leave, blocks the affected slots and marks those appointments as cancelled by the clinic.
- Every affected patient is notified on WhatsApp and gets a priority window (2 hours) to claim the earliest equivalent slots before they open to everyone; another doctor of the same specialty may be suggested.
- A patient booking at the same moment can never book a slot that is being blocked.

### F5. WhatsApp notifications
- All patient notifications are sent on WhatsApp only, as pre-approved utility templates: booking confirmed, reminder, cancelled by clinic, doctor running late, "your turn is near", waitlist offer.
- Patients opt in to WhatsApp updates at registration; no messages are sent without consent.
- Delivery status (sent, delivered, read, failed) is recorded. Undelivered notifications appear on the clinic dashboard so staff can call those patients.
- Development and demos cost nothing: a logging sender is used locally, and demos use Meta's free test number.

### F6. AI assistance
- **Symptom to specialty:** a patient describes symptoms in their own words and gets a suggested specialty with matching doctors and free slots. The suggestion is limited to the clinic's known specialties and always says it is not a diagnosis.
- **Red flags:** symptoms that may be an emergency (for example severe chest pain, stroke signs, heavy bleeding, breathing difficulty) never lead to booking. The patient is told to go to emergency care. Red flags are detected by plain rules in code before any AI call, so the check works even if the model is wrong or unavailable.
- **Clinic FAQ assistant:** answers questions about the clinic (timings, fees, location, parking, what to bring) only from information the clinic has entered. If the answer isn't there, it says so and gives the clinic's phone number instead of guessing.
- **WhatsApp booking assistant:** a patient can book, check or cancel an appointment by chatting on WhatsApp in English, Hindi or Hinglish. The assistant uses the same booking services as the API, so holds, fair booking and every other rule still apply.
- **Works without AI:** if the model is slow or unavailable, symptom routing falls back to keyword rules, the FAQ assistant shows the clinic's contact details, and booking through the normal API is unaffected.
- **Zero cost:** models run locally with Ollama in development; demos may use a free hosted tier. Real patient data is never sent to free hosted tiers.

### F7. Accounts and clinic access
- **Clinic signup:** a clinic signs up with its details and its first admin's name, email and password. The clinic, the admin account and the clinic's default permissions are created together, and the admin is logged in.
- **Staff:** a clinic admin adds doctors, receptionists and other admins by email, with a role. The admin never sets or sees anyone's password. A new person gets an email invitation with a link to set their own password; the link stays valid until the password is set or 72 hours pass, and opening it alone doesn't use it up. The admin can resend an invitation, which cancels the previous link. A person who already has a ClinicQ account (for example a doctor who works at another clinic) gets an email saying they were added to the clinic, and keeps their existing login.
- **Working at several clinics:** one login. After logging in, staff with more than one clinic pick the clinic to work in, and see only that clinic's data until they switch. Staff with one clinic go straight in.
- **Patients:** anyone can register and book; staff can also book as patients with the same account.
- **Permissions:** each role grants a set of permissions (for example receptionists can add leaves but not change weekly schedules), and every action checks a permission, not a role. Each clinic starts with default permissions per role, and its admins can change which permissions doctors and receptionists have. Admins always have every permission, so a clinic can't lock itself out. Changes apply from the staff member's next login or clinic selection.
- **Safety:** an account is locked for 15 minutes after 5 failed logins in a row; passwords need at least 8 characters and can't be a very common password; a clinic can't remove or demote its last admin; removing a staff member ends their membership at that clinic but keeps their account.
- **Isolation:** staff of one clinic can never read or change another clinic's data, even with a valid login.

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
| US-13 | As a patient, I want booking confirmations, reminders and "your turn is near" alerts on WhatsApp. | Should |
| US-14 | As a clinic admin, I want today's average wait and no-show rate. | Could |
| US-15 | As a patient whose appointment is cancelled because the doctor is unavailable, I want to be told on WhatsApp right away and get first pick of new slots. | Must |
| US-16 | As a clinic admin, I want to see how many bookings a leave affects before I confirm it. | Must |
| US-17 | As a patient, I want to choose whether I receive WhatsApp updates. | Must |
| US-18 | As a receptionist, I want to see notifications that failed to deliver so that I can call those patients. | Should |
| US-19 | As a patient, I want to describe my symptoms and be told which kind of doctor to see so that I book the right specialist. | Should |
| US-20 | As a patient with emergency symptoms, I want to be told to go to emergency care instead of being offered a slot. | Must |
| US-21 | As a patient, I want quick answers to questions about the clinic (timings, fees, location) without calling. | Should |
| US-22 | As a clinic admin, I want to manage the clinic information the assistant uses so that its answers stay correct. | Should |
| US-23 | As a patient, I want to book, check or cancel an appointment by chatting on WhatsApp in my own words. | Could |
| US-24 | As a clinic, I want booking and the rest of ClinicQ to keep working when the AI is unavailable. | Must |
| US-25 | As a clinic owner, I want to sign up my clinic with its first admin account so that I can start setting it up straight away. | Must |
| US-26 | As a clinic admin, I want to add doctors and receptionists by email with a role so that they can log in and work at my clinic. | Must |
| US-27 | As a doctor who works at several clinics, I want one login and to pick the clinic I'm working at so that I only see that clinic's patients and schedule. | Must |
| US-28 | As a patient, I want to register and log in so that I can book and track my appointments. | Must |
| US-29 | As a clinic, I want my staff and data kept separate from other clinics so that nobody outside my clinic can see or change them. | Must |
| US-30 | As a new staff member, I want an email invitation to set my own password so that nobody else ever knows it. | Must |
| US-31 | As a clinic admin, I want to choose what doctors and receptionists at my clinic are allowed to do so that roles fit how my clinic works. | Should |

**Acceptance criteria (examples)**
- US-02: given 500 patients request the same slot within one second, exactly one booking exists afterwards.
- US-05: given the doctor's last three consultations took 12 minutes each, a patient with 4 people ahead sees roughly 48 minutes, not 4 × the default slot length.
- US-10: given an offer to 3 patients, when two claim at the same moment, one gets the slot and the other sees "already taken".
- US-15: given a doctor with 18 bookings on 24 Dec, when a leave for 24 Dec is confirmed, all 18 appointments are cancelled by the clinic in one transaction and 18 WhatsApp notifications are queued in the outbox.
- US-16: given the same doctor, the impact preview reports 18 before anything is changed.
- US-19: given "itchy red rash on my arm for a week", the suggestion is Dermatology, with the clinic's dermatologists and their next free slots.
- US-20: given "crushing chest pain and sweating", no slots are shown and the patient is told to seek emergency care, even if the AI model is switched off.
- US-21: given a question the clinic information doesn't cover, the assistant says it doesn't know and shows the clinic's phone number.
- US-24: given the AI model is stopped, symptom routing still returns a keyword-based suggestion and booking through the API succeeds.
- US-25: after signup, the admin's token works for that clinic, and the clinic, the admin and the default permissions exist together; if any part fails, nothing is saved.
- US-26: adding an email that already has an account creates a new clinic membership for that account, not a second account; adding the same person twice to one clinic is rejected.
- US-27: a doctor with memberships at clinics 1 and 7 who picks clinic 7 gets 403 for any clinic 1 staff endpoint until they pick clinic 1.
- US-29: a receptionist of clinic 1 calling a clinic 2 endpoint gets 403, even with a valid token.
- US-30: the invitation link stays valid until the password is set or 72 hours pass; opening the link alone doesn't use it; once used it can't be used again; a resent invitation cancels the previous link; the admin's API response never contains a password or the link's token.
- US-31: an admin who adds the schedule permission to receptionists lets them change weekly schedules after their next login; the admin role's permissions can't be changed; unknown permissions are rejected; one clinic's changes don't affect other clinics.

## 6. Non-functional requirements

| Area | Target |
| --- | --- |
| Correctness | Zero double bookings under concurrent load, proven by tests and a k6 load test |
| Performance | p95 under 300 ms for hold and booking at 500 concurrent users |
| Real-time | Queue updates reach connected patients within 3 seconds |
| Availability | Booking works when the payment service is down (pay at clinic) |
| Security | BCrypt passwords; short-lived JWTs (1 hour); staff tokens scoped to one clinic; permission checks per clinic; clinic isolation; login lockout after repeated failures; rate limits |
| Privacy | No medical records; no personal data in logs or events |
| Operability | Correlation IDs in logs, Prometheus metrics, health checks |
| Notifications | WhatsApp utility templates via the Cloud API; sent only after the transaction commits (outbox); zero cost in development and demos |
| AI | Spring AI behind an interface with a non-AI fallback; AI calls time out after 5 seconds; red-flag checks in plain code; no real patient data sent to free hosted models; zero cost in development and demos |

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
| D | Events and Whatsapp notifications; doctor-unavailability handling (F4) |
| E | Waitlist auto-fill (F2) |
| F | Metrics, load tests, Docker, CI, deployment |
| G1 | AI symptom routing and clinic FAQ assistant (F6), built after A |
| G2 | WhatsApp booking assistant (F6), built after B |
| Later | Patient documents: clinics share prescriptions and reports with patients through secure, expiring links sent on WhatsApp and email, with consent, access control and retention rules |