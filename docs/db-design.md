# Database design

| Field | Value |
| --- | --- |
| Status | Design v0.1. Tables are created by Flyway migrations as their sessions ship |
| Database | PostgreSQL 16 (see [ADR-002](adr/ADR-002-postgresql-flyway.md)) |
| Last updated | 2026-12-06 |

## 1. Entity-relationship diagram (appointment-service)

```mermaid
erDiagram
    CLINICS ||--o{ DOCTORS : employs
    DOCTORS ||--o{ SCHEDULES : "works by"
    DOCTORS ||--o{ LEAVES : takes
    DOCTORS ||--o{ SLOTS : has
    USERS ||--o{ SLOTS : "holds (temporarily)"
    SLOTS ||--o| APPOINTMENTS : "booked as"
    USERS ||--o{ APPOINTMENTS : books
    DOCTORS ||--o{ QUEUE_TOKENS : serves
    USERS ||--o{ QUEUE_TOKENS : takes
    USERS ||--o| DOCTORS : "logs in as"
```

## 2. Tables

### users
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| full_name | varchar(120) not null | |
| email | varchar(160) not null unique | stored lower-case |
| phone | varchar(20) | |
| password_hash | varchar(100) not null | BCrypt |
| role | varchar(20) not null | `PATIENT`, `DOCTOR`, `CLINIC_ADMIN` (check constraint) |
| created_at | timestamptz not null default now() | |

### clinics
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| name | varchar(120) not null | |
| area | varchar(80) not null | used in search |
| city | varchar(80) not null | |
| created_at | timestamptz not null default now() | |

### doctors
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| clinic_id | bigint not null FK → clinics | |
| user_id | bigint unique FK → users | the doctor's login, if any |
| full_name | varchar(120) not null | |
| specialty | varchar(80) not null | used in search |
| avg_consult_minutes | int not null default 10 | drives the expected-wait estimate |
| active | boolean not null default true | |

### schedules
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| doctor_id | bigint not null FK → doctors | |
| day_of_week | smallint not null | 1 = Monday … 7 = Sunday |
| start_time / end_time | time not null | check `start_time < end_time` |
| slot_minutes | int not null | e.g. 15 |

Unique: `(doctor_id, day_of_week, start_time)`.

### leaves
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| doctor_id | bigint not null FK → doctors | |
| from_date / to_date | date not null | check `from_date <= to_date` |
| reason | varchar(200) | |

### slots
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| doctor_id | bigint not null FK → doctors | |
| starts_at / ends_at | timestamptz not null | |
| status | varchar(12) not null | `AVAILABLE`, `HELD`, `BOOKED`, `BLOCKED` |
| held_by | bigint FK → users | set only while `HELD` |
| hold_expires_at | timestamptz | set only while `HELD` |
| version | bigint not null default 0 | optimistic-lock column, kept for ADR-003 experiments |

Unique: `(doctor_id, starts_at)`, so the same slot can't be generated twice.

### appointments
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| slot_id | bigint not null FK → slots | see the partial unique index below |
| patient_id | bigint not null FK → users | |
| status | varchar(12) not null | `CONFIRMED`, `CHECKED_IN`, `COMPLETED`, `CANCELLED`, `NO_SHOW` |
| payment_mode | varchar(14) not null | `ONLINE`, `PAY_AT_CLINIC` |
| created_at | timestamptz not null default now() | |

**Partial unique index:** `unique (slot_id) where status <> 'CANCELLED'`. A slot can have at most one live appointment, which is the database's last line of defence against double booking, while cancelled rows stay as history and the slot can be booked again.

### queue_tokens
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| doctor_id | bigint not null FK → doctors | |
| patient_id | bigint not null FK → users | |
| token_date | date not null | |
| token_no | int not null | |
| appointment_id | bigint FK → appointments | set for booked patients who check in |
| status | varchar(10) not null | `WAITING`, `CALLED`, `DONE`, `SKIPPED` |
| created_at | timestamptz not null default now() | |

Unique: `(doctor_id, token_date, token_no)`, so token numbers can't repeat.

### idempotency_keys
| Column | Type | Notes |
| --- | --- | --- |
| user_id | bigint not null | |
| idem_key | varchar(64) not null | |
| endpoint | varchar(80) not null | |
| request_hash | char(64) not null | SHA-256 of the request body |
| response_status | int | |
| response_body | jsonb | |
| expires_at | timestamptz not null | 24 hours after creation |

Primary key: `(user_id, idem_key)`.

### outbox
| Column | Type | Notes |
| --- | --- | --- |
| id | uuid PK | |
| aggregate_type | varchar(40) not null | e.g. `appointment`, `queue` |
| aggregate_id | varchar(40) not null | used as the Kafka key |
| event_type | varchar(60) not null | e.g. `AppointmentConfirmed`, `QueueAdvanced` |
| payload | jsonb not null | |
| created_at | timestamptz not null default now() | |
| sent_at | timestamptz | null until the relay publishes it |

**payment-service** keeps its own `payments` table (id, appointment_id, amount_paise bigint, status, gateway_ref, created_at) and never reads appointment-service tables directly.

## 3. State machines

**Slot:** `AVAILABLE → HELD → BOOKED`; `HELD → AVAILABLE` (hold expired or released); `BOOKED → AVAILABLE` (cancelled or no-show); `AVAILABLE → BLOCKED` (leave).

**Appointment:** `CONFIRMED → CHECKED_IN → COMPLETED`; `CONFIRMED → CANCELLED`; `CONFIRMED → NO_SHOW`.

## 4. Indexes

| Index | Why |
| --- | --- |
| appointments `(slot_id)` unique where `status <> 'CANCELLED'` | At most one live appointment per slot |
| slots `(doctor_id, starts_at)` (from the unique constraint) | "Free slots for doctor X on date Y", the most frequent query |
| slots `(status, hold_expires_at)` where `status = 'HELD'` | The hold-expiry job finds expired holds quickly |
| doctors `(specialty)`, clinics `(area)` | Search filters |
| appointments `(patient_id, created_at desc)` | "My appointments" |
| outbox `(created_at)` where `sent_at is null` | The relay polls only unsent events |

Each index is checked with `EXPLAIN ANALYZE` once there is test data.

## 5. Migration plan

| Migration | Contents | Session |
| --- | --- | --- |
| `V1__users_clinics_doctors.sql` | users, clinics, doctors, schedules, leaves | 6–7 |
| `V2__slots.sql` | slots and their indexes | 7–8 |
| `V3__appointments_idempotency.sql` | appointments (with the partial unique index), idempotency_keys | 13–15 |
| `V4__outbox.sql` | outbox | 19 |
| `V5__queue_tokens.sql` | queue_tokens | 22 |

`users` comes first because `doctors.user_id` and `slots.held_by` reference it.

Applied migrations are never edited; fixes go in a new migration.
