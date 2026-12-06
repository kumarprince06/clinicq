# Architecture

| Field | Value |
| --- | --- |
| Status | Design v0.1. Components are marked **Built** or **Planned** and updated as each session lands |
| Last updated | 2026-12-06 |

## 1. Context

ClinicQ helps small clinics and hospital OPDs run appointments and walk-in queues. Patients search doctors, book slots or take walk-in tokens, and follow their live queue position. Doctors call the next patient. Clinic admins manage doctors, schedules and leaves. The system's hardest requirement is correctness under concurrency: a slot must never be booked twice, even when many patients book at the same moment or retry on a slow network.

## 2. Services

| Service | Responsibility | Data it owns | Talks to | Status |
| --- | --- | --- | --- | --- |
| appointment-service | Auth, clinics, doctors, schedules, slots, holds, appointments, walk-in tokens, live queue | PostgreSQL (`clinicq` database); Redis for queue state, cache and rate limits | payment-service over REST; publishes events to Kafka | Skeleton built (Session 1) |
| payment-service | Consultation-fee payments through a mock gateway | Its own `payments` tables | Called by appointment-service | Planned (Session 17) |
| notification-service | Confirmations, reminders, "3 patients away" alerts | `processed_events` table for idempotent consumption | Consumes Kafka `appointment-events`; sends email (Mailpit locally) | Planned (Session 21) |

## 3. Diagram

```mermaid
flowchart LR
    P[Patient client / Swagger UI] -->|REST + JWT| A[appointment-service]
    D[Doctor / Clinic admin] -->|REST + JWT| A
    A --> PG[(PostgreSQL 16)]
    A --> R[(Redis)]
    A -->|REST · timeout, retry, circuit breaker| PAY[payment-service]
    A -->|transactional outbox → relay| K{{Kafka: appointment-events}}
    K --> N[notification-service]
    N --> M[Email · SMS mock]
    A -.->|Server-Sent Events| P
```

## 4. Key flows

### 4.1 Booking a slot (Planned: Sessions 13–15, 19–20)

1. The patient asks for a doctor's free slots (`GET /doctors/{id}/slots?date=`).
2. The patient holds a slot (`POST /holds`). The service runs one atomic conditional update that changes the slot from `AVAILABLE` to `HELD` only if nobody else holds it, and sets `hold_expires_at` to now + 5 minutes. If no row was updated, it returns `409 SLOT_UNAVAILABLE`. See [ADR-003](adr/ADR-003-slot-locking.md).
3. The patient confirms (`POST /appointments`) with an `Idempotency-Key` header. In **one transaction**, the service:
   - claims the idempotency key (or returns the stored response if this is a retry)
   - checks the hold still belongs to this patient and has not expired
   - marks the slot `BOOKED` and inserts the appointment (a partial unique index allows only one live appointment per slot, so the database rejects a second one)
   - writes an `AppointmentConfirmed` event to the `outbox` table
   - stores the response against the idempotency key
4. The outbox relay publishes the event to Kafka, keyed by doctor ID.
5. notification-service sends the confirmation.

### 4.2 Hold expiry and no-shows (Planned: Session 14)

- A scheduled job runs every 30 seconds and returns expired holds (`HELD` and `hold_expires_at < now()`) to `AVAILABLE`.
- Fifteen minutes after a slot's start time, a booked patient who hasn't checked in is marked `NO_SHOW`, and the slot is released for walk-ins.
- The jobs use conditional updates, so running them on several instances at once is harmless. ShedLock will stop duplicate runs when the service is scaled out to more than one instance.

### 4.3 Walk-in tokens and the live queue (Planned: Sessions 3, 22)

1. A walk-in patient takes a token (`POST /tokens`). Token numbers are unique per doctor per day (database constraint).
2. Each doctor's queue for today is kept in a Redis sorted set: booked patients are ordered by slot time, walk-ins by token time.
3. The doctor calls the next patient (`POST /queues/{doctorId}/next`). The queue advances and a `QueueAdvanced` event is written to the outbox.
4. Waiting patients connected to `GET /queues/{doctorId}/stream` receive their new position and expected wait over Server-Sent Events.
5. Expected wait = patients ahead × the doctor's average consultation time (`doctors.avg_consult_minutes`).

### 4.4 Payment with fallback (Planned: Sessions 17–18)

1. After booking, appointment-service calls payment-service with a timeout, retries and a circuit breaker (Resilience4j).
2. If payment-service is slow or down, the appointment stays confirmed with `payment_mode = PAY_AT_CLINIC`, so payment never blocks a booking.

## 5. Cross-cutting concerns

| Concern | Approach | Where | Status |
| --- | --- | --- | --- |
| No double booking | Atomic conditional update for holds + partial unique index on `appointments.slot_id` | [ADR-003](adr/ADR-003-slot-locking.md) | Planned |
| Safe retries | `Idempotency-Key` header; response stored in the same transaction | api.md | Planned |
| Reliable events | Transactional outbox → Kafka; idempotent consumers | ADR (Session 19) | Planned |
| Auth | JWT bearer tokens; roles PATIENT, DOCTOR, CLINIC_ADMIN | ADR (Session 11) | Planned |
| Errors | RFC 7807 `ProblemDetail` with stable error codes | api.md | Planned |
| Schema changes | Flyway migrations only; Hibernate `validate` | [ADR-002](adr/ADR-002-postgresql-flyway.md) | Built |
| Testing | JUnit 5; integration tests on PostgreSQL 16 via Testcontainers | appointment-service tests | Built |
| Observability | Correlation ID in every log line; Micrometer metrics; Prometheus + Grafana | Sessions 10, 25 | Planned |
| Rate limiting | Bucket4j on hold and booking endpoints (HTTP 429) | Session 23 | Planned |

## 6. Deployment (Planned: Sessions 27–29)

- Multi-stage Dockerfile per service.
- One `docker compose up` starts the services and PostgreSQL, Redis, Kafka, Mailpit, Prometheus and Grafana.
- Hosted on one small cloud VM, with the Swagger UI link in the README.
- GitHub Actions runs the build and all tests on every push.
