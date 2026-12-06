# ClinicQ: Product Requirements (PRD)

| Field | Value |
| --- | --- |
| Author | TODO: your name |
| Status | Draft v0.1 |
| Last updated | TODO: date |

> How to use this template: replace every TODO in your own words. Keep each section short.
> Write "hypothesis" next to anything you have not yet confirmed with real users, and update it after your user research.

## 1. Problem statement

TODO (3–4 sentences): who has the problem, what happens today, why it matters.

Evidence (from docs/user-research.md):
- TODO: quote or number from interview 1
- TODO: quote or number from interview 2

## 2. Users

| User | Goal | Main pain today |
| --- | --- | --- |
| Patient | See the doctor without wasting hours | TODO |
| Doctor | See patients on time, fewer no-shows | TODO |
| Clinic admin / receptionist | Manage schedules, answer fewer "how long?" questions | TODO |

## 3. Goals and non-goals

**Goals (MVP)**
- TODO: e.g. a patient can book a slot in under 1 minute
- TODO: a patient always knows their queue position and expected wait
- TODO: a slot can never be double-booked

**Non-goals (not in MVP)**
- TODO: e.g. video consultations, prescriptions, insurance claims, multiple languages

## 4. User stories

Format: *As a <user>, I want <action> so that <benefit>.* Add acceptance criteria to each.

| ID | Story | Priority |
| --- | --- | --- |
| US-01 | As a patient, I want to search doctors by specialty, area and date so that I can find an available slot. | Must |
| US-02 | As a patient, I want to book a slot so that I don't have to queue on arrival. | Must |
| US-03 | TODO: walk-in token | Must |
| US-04 | TODO: live queue position | Must |
| US-05 | TODO: "3 patients away" alert | Should |
| US-06 | TODO: doctor calls next patient | Must |
| US-07 | TODO: admin manages schedules and leaves | Must |
| US-08 | TODO: auto no-show release | Should |
| US-09 | TODO: pay consultation fee online, pay-at-clinic fallback | Could |

Example acceptance criteria for US-02:
- Given a free slot, when I book it, then it is held for 5 minutes until I confirm.
- Given two patients book the same slot at the same moment, exactly one succeeds and the other sees the next free slots.
- Given I tap "book" twice on a slow network, only one appointment is created.

## 5. Functional requirements

TODO: list FR-01, FR-02 … grouped by area (search, booking, queue, notifications, admin, auth).

## 6. Non-functional requirements

| Area | Requirement |
| --- | --- |
| Correctness | No double booking under concurrent requests |
| Performance | TODO: e.g. p95 booking API latency under 300 ms at 500 concurrent users |
| Availability | TODO |
| Security | Passwords hashed (BCrypt), JWT auth, role-based access, no PII in logs |
| Privacy | TODO: what patient data you store and for how long |

## 7. Success measures

- TODO: e.g. average waiting-room time, no-show rate, time to book

## 8. Release plan

| Phase | Scope | Target |
| --- | --- | --- |
| MVP | Search, booking, walk-in tokens, live queue, auth | TODO |
| v1.1 | Alerts, payments, no-show automation | TODO |

## 9. Open questions

- TODO: anything you don't know yet
