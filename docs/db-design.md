# Database design

> Draft for Session 2. Every change ships as a Flyway migration (`V<n>__description.sql`); this file explains the *why*.

## Entity-relationship diagram

```mermaid
erDiagram
    CLINIC ||--o{ DOCTOR : employs
    DOCTOR ||--o{ SCHEDULE : "works by"
    DOCTOR ||--o{ SLOT : has
    SLOT ||--o| APPOINTMENT : "booked as"
    PATIENT ||--o{ APPOINTMENT : books
    DOCTOR ||--o{ QUEUE_TOKEN : "serves"
    PATIENT ||--o{ QUEUE_TOKEN : holds
    APPOINTMENT ||--o| PAYMENT : "paid by"
```

## Tables (draft)

| Table | Key columns | Notes |
| --- | --- | --- |
| clinics | id, name, area, city | |
| doctors | id, clinic_id, name, specialty, avg_consult_minutes | avg_consult_minutes drives the wait estimate |
| schedules | id, doctor_id, day_of_week, start_time, end_time, slot_minutes | weekly template |
| slots | id, doctor_id, starts_at, status, version | status: AVAILABLE / HELD / BOOKED / BLOCKED; `version` if you choose optimistic locking |
| users | id, email, password_hash, role | role: PATIENT / DOCTOR / CLINIC_ADMIN |
| appointments | id, slot_id (unique), patient_id, status, created_at | unique slot_id is the database's last line of defence against double booking |
| queue_tokens | id, doctor_id, patient_id, token_date, token_no | unique (doctor_id, token_date, token_no) |
| payments | id, appointment_id, amount_paise, status, gateway_ref | money in paise (integers), never floating point |
| idempotency_keys | user_id, idem_key, request_hash, response_body, expires_at | primary key (user_id, idem_key) |
| outbox | id, aggregate_id, event_type, payload, created_at, sent_at | written in the same transaction as the change |

## Indexes (plan)

| Index | Why |
| --- | --- |
| slots (doctor_id, starts_at) | "free slots for doctor X on date Y" is the hottest query |
| appointments (patient_id, created_at desc) | "my appointments" |
| outbox (sent_at) where sent_at is null | relay polls unsent rows |

TODO: confirm each index with `EXPLAIN ANALYZE` once there is data.
