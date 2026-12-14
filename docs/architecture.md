# Architecture

| Field | Value |
| --- | --- |
| Version | 0.2 |
| Last updated | 2026-12-10 |

## 1. Context

ClinicQ serves many clinics from one deployment. Patients book slots or join walk-in queues and follow a live, self-correcting queue. Doctors call patients and report delays. Clinic admins manage doctors, schedules and the daily slot release. The hardest requirements are correctness under concurrency (no double booking, fair claims) and real-time updates that stay correct across several app instances.

## 2. Services

| Service | Responsibility | Data | Status |
| --- | --- | --- | --- |
| appointment-service | Auth, clinics, doctors, schedules, slots, holds, appointments, queue, ETA, waitlist, offers | PostgreSQL; Redis (rate limits, Pub/Sub) | Skeleton built |
| notification-service | Emails/SMS for bookings, reminders, delays, offers, "turn near" | Own `processed_events` table | Planned |
| payment-service | Consultation fee through a mock gateway | Own `payments` table | Planned |

Java services live under `backend/` as Maven modules; the web client will live in `frontend/` ([ADR-001](adr/ADR-001-monorepo.md)).

## 3. Diagram

```mermaid
flowchart LR
    P[Patient app] -->|REST + JWT| A[appointment-service]
    S[Doctor / reception] -->|REST + JWT| A
    A --> PG[(PostgreSQL 16)]
    A <--> R[(Redis)]
    A -->|transactional outbox → relay| K{{Kafka}}
    K --> N[notification-service]
    N --> E[Email / SMS mock]
    A -->|REST · timeout, retry, circuit breaker| PAY[payment-service]
    A -.->|Server-Sent Events| P
```

## 4. Multi-tenancy

- One schema; every clinic-owned table has `clinic_id` ([ADR-004](adr/ADR-004-multi-tenancy.md)).
- A request filter resolves the clinic: from the path (`/clinics/{clinicId}/...`) for patients, and from the JWT `clinic_id` claim for doctors and admins, who must match the path.
- Hibernate's `@TenantId` adds `clinic_id` to every query on clinic-owned entities, so forgetting a filter can't leak another clinic's data.
- Patients are platform-wide users and can book at any clinic.

## 5. Key flows

### 5.1 Slot release and booking (F3)
1. A daily job generates slots from each doctor's weekly schedule, skipping leaves. Slots for a date become bookable at the clinic's `release_time`, `booking_window_days` ahead.
2. `POST /holds` runs one conditional update: `AVAILABLE → HELD` with `hold_expires_at = now + 5 min`, only if the slot is free or its hold has expired. Zero rows updated means `409 SLOT_UNAVAILABLE` ([ADR-003](adr/ADR-003-slot-locking.md)).
3. `POST /appointments` (with `Idempotency-Key`) in one transaction: claims the key or returns the stored response, checks the hold belongs to the patient, marks the slot `BOOKED`, inserts the appointment (a partial unique index allows one live appointment per slot), writes `AppointmentBooked` to the outbox, stores the response.
4. Rate limits (Bucket4j on Redis) cap holds per user and per IP.

### 5.2 Live queue and ETA (F1)
1. A booked patient checks in, or a walk-in takes a token; both become `queue_entries` for that doctor and day.
2. Order: each entry has a score = arrival minute − priority boost (20 min for priority, 0 otherwise). A booked patient's arrival is their slot time if they check in before it. The queue is sorted by score, so priority moves someone ahead by at most 20 minutes of arrivals and nobody is skipped indefinitely ([ADR-005](adr/ADR-005-eta-algorithm.md)).
3. The doctor calls next: the current consultation ends (duration recorded), the next one starts.
4. ETA for the patient at position *p*: `now + max(0, avg − elapsed of current) + (p − 1) × avg`, where `avg` is an exponentially weighted moving average of today's consultation durations (α = 0.3), seeded with the doctor's default length.
5. A reported delay adds its minutes until the doctor starts the next consultation.
6. Every queue change publishes to Redis channel `queue:{doctorId}`; each instance forwards it to its own SSE connections ([ADR-006](adr/ADR-006-realtime-sse-redis-pubsub.md)). It also writes `QueueAdvanced` (and `PatientNearTurn` when someone reaches position 3) to the outbox.

### 5.3 No-show and waitlist auto-fill (F2)
1. Every minute a job (ShedLock: one instance at a time) marks booked patients who haven't checked in 15 minutes after their slot start as `NO_SHOW`. Cancellations follow the same path.
2. The freed slot becomes `OFFERED`; offers go to the first 3 waiting entries for that doctor, date and time window, oldest first, with a 2-minute expiry.
3. `POST /offers/{id}/claim` runs one conditional update: `OFFERED → BOOKED` only if still offered and not expired. The winner's offer becomes `CLAIMED`, the others `LOST` ([ADR-008](adr/ADR-008-waitlist-offers.md)).
4. If nobody claims in 2 minutes, the next 3 are offered; when the list is empty, the slot returns to `AVAILABLE`.

### 5.4 Notifications (Phase D)
Business code writes events to the `outbox_events` table in the same transaction as the change. A relay publishes them to Kafka (`clinicq.appointment-events`, `clinicq.queue-events`). notification-service consumes them idempotently and sends emails or SMS; failed messages are retried, then parked on a dead-letter topic ([ADR-007](adr/ADR-007-outbox-kafka.md)).

### 5.5 Payment with fallback
appointment-service calls payment-service with a timeout, retries and a circuit breaker. If it is slow or down, the appointment stays booked with `payment_mode = PAY_AT_CLINIC`.

## 6. Cross-cutting concerns

| Concern | Approach | Status |
| --- | --- | --- |
| Double booking | Conditional updates + partial unique index | Planned |
| Safe retries | `Idempotency-Key`, response stored in the same transaction | Planned |
| Clinic isolation | `clinic_id` + Hibernate `@TenantId` | Planned |
| Real-time | SSE + Redis Pub/Sub, virtual threads for open connections | Planned |
| Reliable events | Outbox → Kafka, idempotent consumers, DLT | Planned |
| Scheduled jobs | ShedLock so each job runs on one instance | Planned |
| Auth | JWT (HS256, 1 hour) via Spring Security's resource server; clinic memberships; staff tokens scoped to one clinic; per-clinic permissions | In progress |
| Errors | RFC 7807 `ProblemDetail` with stable codes | Planned |
| Schema | Flyway migrations; Hibernate `validate` ([ADR-002](adr/ADR-002-postgresql-flyway.md)) | Built |
| Testing | Testcontainers (PostgreSQL now; Redis, Kafka later) | Built |
| Observability | Correlation IDs, Micrometer, Prometheus, Grafana; business metrics (avg wait, no-show rate) | Planned |

## 7. Deployment (planned)

Docker image per service; one `docker compose up` starts services, PostgreSQL, Redis, Kafka, Mailpit, Prometheus and Grafana; hosted on one VM; GitHub Actions runs build and tests on every push.