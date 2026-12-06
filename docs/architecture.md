# Architecture

> Status: draft. Update this file whenever a session changes the design, and link the ADR that explains why.

## 1. Context

TODO (2–3 sentences): what the system does and who uses it (patients, doctors, clinic admins).

## 2. Services

| Service | Responsibility | Owns data | Talks to |
| --- | --- | --- | --- |
| appointment-service | Clinics, doctors, schedules, slots, appointments, walk-in tokens, live queue, auth | PostgreSQL (`clinicq` schema), Redis (queue, cache, rate limits) | payment-service (REST), Kafka (publishes events) |
| payment-service | Consultation-fee payments (mock gateway) | Its own tables | Called by appointment-service |
| notification-service | Confirmations, reminders, "your turn is near" alerts | Processed-event table | Consumes Kafka events, sends email (Mailpit locally) |

## 3. Diagram

GitHub renders this Mermaid diagram automatically. Update it as you add pieces.

```mermaid
flowchart LR
    P[Patient app / Swagger] -->|REST + JWT| A[appointment-service]
    D[Doctor / Admin] -->|REST + JWT| A
    A --> PG[(PostgreSQL)]
    A --> R[(Redis)]
    A -->|REST, circuit breaker| PAY[payment-service]
    A -->|outbox → Kafka| K{{Kafka: appointment-events}}
    K --> N[notification-service]
    N --> M[Email / SMS mock]
    A -.->|SSE: live queue| P
```

## 4. Key flows

Describe each as numbered steps; add a sequence diagram when it's built.

### 4.1 Booking a slot
1. TODO: patient requests a hold → slot locked for 5 minutes
2. TODO: patient confirms with an Idempotency-Key header
3. TODO: appointment saved + `AppointmentConfirmed` written to the outbox in the same transaction
4. TODO: outbox relay publishes to Kafka → notification-service sends confirmation

### 4.2 Live queue
TODO: doctor taps "Next patient" → queue advances in Redis → patients get their new position over SSE

### 4.3 No-show handling
TODO

## 5. Cross-cutting concerns

| Concern | Approach | ADR |
| --- | --- | --- |
| Concurrency (no double booking) | TODO: decide in Session 13 | ADR-003 |
| Idempotency | Idempotency-Key header, stored response | TODO |
| Auth | JWT, roles PATIENT / DOCTOR / CLINIC_ADMIN | TODO |
| Errors | RFC 7807 ProblemDetail | TODO |
| Observability | Correlation ID in logs, Micrometer metrics | TODO |
| Schema changes | Flyway migrations only | ADR-002 |

## 6. Deployment

TODO (Session 27–29): Docker images, compose on one VM, URL.
