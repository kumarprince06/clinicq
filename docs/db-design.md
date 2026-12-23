# Database design

| Field | Value |
| --- | --- |
| Version | 0.2 |
| Database | PostgreSQL 16 ([ADR-002](adr/ADR-002-postgresql-flyway.md)) |
| Last updated | 2026-12-10 |

Every clinic-owned table has `clinic_id` ([ADR-004](adr/ADR-004-multi-tenancy.md)). Timestamps are `timestamptz`.

## 1. ER diagram

```mermaid
erDiagram
    CLINICS ||--o{ DOCTORS : employs
    USERS ||--o{ CLINIC_MEMBERSHIPS : holds
    CLINICS ||--o{ CLINIC_MEMBERSHIPS : "staffed by"
    CLINICS ||--o{ CLINIC_ROLE_PERMISSIONS : configures
    USERS ||--o{ ACCOUNT_TOKENS : receives
    DOCTORS ||--o{ SCHEDULES : "works by"
    DOCTORS ||--o{ LEAVES : takes
    DOCTORS ||--o{ SLOTS : has
    SLOTS ||--o{ APPOINTMENTS : "booked as"
    USERS ||--o{ APPOINTMENTS : books
    DOCTORS ||--o{ QUEUE_ENTRIES : serves
    QUEUE_ENTRIES ||--o| CONSULTATIONS : becomes
    DOCTORS ||--o{ WAITLIST_ENTRIES : "waited for"
    SLOTS ||--o{ SLOT_OFFERS : "offered as"
    WAITLIST_ENTRIES ||--o{ SLOT_OFFERS : receives
```

## 2. Tables

### clinics
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| name, area, city | varchar | search |
| timezone | varchar(40) default 'Asia/Kolkata' | |
| release_time | time default '08:00' | when slots for a new date open |
| booking_window_days | int default 7 | how far ahead slots open |
| created_at | timestamptz | |

### users
One row per person. Any user can book as a patient; staff roles live in `clinic_memberships`.

| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| first_name, last_name, email (unique, lower-case), phone | varchar | |
| password_hash | varchar(100), nullable | BCrypt; null until an invited person sets their password (they can't log in before that) |
| failed_logins | int default 0 | reset on a successful login |
| locked_until | timestamptz, nullable | set for 15 minutes after 5 failed logins in a row |
| created_at | timestamptz | |

### clinic_memberships
A person's job at one clinic. A doctor at three clinics has three rows, with one role at each.

| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| user_id | bigint FK users | |
| clinic_id | bigint FK clinics | |
| role | varchar(20) | `DOCTOR`, `RECEPTIONIST`, `CLINIC_ADMIN` |
| created_at | timestamptz | |

Unique `(user_id, clinic_id)`: one role per person per clinic.

### account_tokens
One-time links sent by email: staff invitations now, password resets later.

| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| user_id | bigint FK users | |
| purpose | varchar(20) | `INVITE` (later `PASSWORD_RESET`) |
| token_hash | varchar(64) | SHA-256 of the token in the link; the token itself is never stored |
| expires_at | timestamptz | 72 hours for invitations |
| used_at | timestamptz, nullable | set when the password is set (not when the link is opened); a used or replaced token is rejected |
| created_at | timestamptz | |

### clinic_role_permissions
What each role may do at one clinic. Seeded from the defaults in code when a clinic signs up; admins can change the rows for `DOCTOR` and `RECEPTIONIST`. `CLINIC_ADMIN` has no rows: it always has every permission.

| Column | Type | Notes |
| --- | --- | --- |
| clinic_id | bigint FK clinics | |
| role | varchar(20) | `DOCTOR` or `RECEPTIONIST` |
| permission | varchar(40) | a value of the `Permission` enum in code |

Primary key `(clinic_id, role, permission)`.

### doctors
`id`, `clinic_id`, `user_id` (nullable; one person can be a doctor at several clinics, one row per clinic), `first_name`, `last_name`, `specialty`, `default_consult_minutes` (default 10), `active`.

### schedules
`id`, `clinic_id`, `doctor_id`, `day_of_week` (1–7), `start_time`, `end_time`, `slot_minutes`. Unique `(doctor_id, day_of_week, start_time)`.

### leaves
`id`, `clinic_id`, `doctor_id`, `from_date`, `to_date`, `reason`.

### slots
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| clinic_id, doctor_id | bigint | |
| starts_at, ends_at | timestamptz | unique `(doctor_id, starts_at)` |
| status | varchar(12) | `AVAILABLE`, `HELD`, `BOOKED`, `OFFERED`, `BLOCKED` |
| held_by | bigint FK users | while `HELD` |
| hold_expires_at | timestamptz | while `HELD` |
| offer_expires_at | timestamptz | while `OFFERED` |
| released_at | timestamptz | becomes bookable at this time |
| version | bigint | kept for locking experiments |

### appointments
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| clinic_id, slot_id, patient_id | bigint | |
| status | varchar(16) | `BOOKED`, `CHECKED_IN`, `COMPLETED`, `CANCELLED`, `NO_SHOW` |
| source | varchar(10) | `BOOKING` or `WAITLIST` |
| payment_mode | varchar(14) | `ONLINE`, `PAY_AT_CLINIC` |
| created_at | timestamptz | |

**Partial unique index** `(slot_id) WHERE status NOT IN ('CANCELLED','NO_SHOW')`: one live appointment per slot; cancelled and no-show rows stay as history.

### queue_entries
| Column | Type | Notes |
| --- | --- | --- |
| id | bigserial PK | |
| clinic_id, doctor_id, patient_id | bigint | |
| queue_date | date | |
| token_no | int | unique `(doctor_id, queue_date, token_no)` |
| appointment_id | bigint, nullable | set for booked patients |
| kind | varchar(8) | `BOOKED`, `WALK_IN` |
| priority | boolean default false | set by reception |
| arrival_at | timestamptz | slot time if checked in early, else check-in time |
| status | varchar(16) | `WAITING`, `CALLED`, `IN_CONSULTATION`, `DONE`, `SKIPPED`, `LEFT` |
| created_at | timestamptz | |

### consultations
`id`, `clinic_id`, `doctor_id`, `queue_entry_id` (unique), `started_at`, `ended_at`. Feeds the ETA average ([ADR-005](adr/ADR-005-eta-algorithm.md)).

### doctor_days
`clinic_id`, `doctor_id`, `day`, `avg_consult_seconds`, `completed_count`, `delay_minutes`, `updated_at`. Primary key `(doctor_id, day)`. Running state for ETA.

### waitlist_entries
`id`, `clinic_id`, `doctor_id`, `patient_id`, `wanted_date`, `from_time`, `to_time`, `status` (`WAITING`, `OFFERED`, `BOOKED`, `EXPIRED`, `CANCELLED`), `created_at`. Partial unique `(patient_id, doctor_id, wanted_date) WHERE status IN ('WAITING','OFFERED')`.

### slot_offers
`id`, `clinic_id`, `slot_id`, `waitlist_entry_id`, `status` (`OPEN`, `CLAIMED`, `LOST`, `EXPIRED`), `offered_at`, `expires_at`, `claimed_at`. Unique `(slot_id, waitlist_entry_id)`.

### idempotency_keys
`user_id`, `idem_key`, `endpoint`, `request_hash`, `response_status`, `response_body` (jsonb), `expires_at`. Primary key `(user_id, idem_key)`.

### outbox_events
`id` (uuid), `aggregate_type`, `aggregate_id`, `event_type`, `payload` (jsonb), `created_at`, `published_at`, `attempts`, `last_error`. Partial index on `created_at` where `published_at IS NULL` ([ADR-007](adr/ADR-007-outbox-kafka.md)).

### shedlock
Standard ShedLock table so each scheduled job runs on one instance.

## 3. State machines

**Slot:** `AVAILABLE → HELD → BOOKED`; `HELD → AVAILABLE` (expired/released); `BOOKED → OFFERED` (cancelled or no-show, waitlist exists) `→ BOOKED` (claimed) or `→ AVAILABLE` (nobody claimed); `AVAILABLE → BLOCKED` (leave).

**Appointment:** `BOOKED → CHECKED_IN → COMPLETED`; `BOOKED → CANCELLED`; `BOOKED → NO_SHOW`.

**Queue entry:** `WAITING → CALLED → IN_CONSULTATION → DONE`; `WAITING → SKIPPED | LEFT`.

## 4. Indexes

| Index | Why |
| --- | --- |
| slots `(doctor_id, starts_at)` unique | Bookable slots for a doctor and date |
| slots `(status, hold_expires_at)` where `status='HELD'` | Hold-expiry job |
| slots `(status, offer_expires_at)` where `status='OFFERED'` | Offer-expiry job |
| appointments `(slot_id)` partial unique | One live appointment per slot |
| appointments `(status, slot_id)` where `status='BOOKED'` | No-show job |
| queue_entries `(doctor_id, queue_date, status)` | Today's queue |
| waitlist_entries `(doctor_id, wanted_date, created_at)` where `status='WAITING'` | Pick the first 3 to offer |
| outbox_events `(created_at)` where `published_at IS NULL` | Relay polling |

## 5. Migration plan

| Migration | Contents | Phase |
| --- | --- | --- |
| `V1__clinics_users_doctors.sql` | clinics, users, doctors, schedules, leaves | A |
| `V2__slots.sql` | slots | A |
| `V3__clinic_memberships.sql` | clinic_memberships, account_tokens, clinic_role_permissions; users loses role and clinic_id, gains failed_logins and locked_until, password_hash becomes nullable; doctors.user_id no longer unique | A |
| `V4__refresh_tokens.sql` | refresh_tokens | A |
| `V5__appointments_idempotency.sql` | appointments, idempotency_keys; slot hold columns | B |
| `V6__queue.sql` | queue_entries, consultations, doctor_days | C |
| `V7__outbox_notifications.sql` | outbox_events, notifications (delivery status); users.whatsapp_opt_in | D |
| `V8__waitlist.sql` | waitlist_entries, slot_offers; slot offer columns; shedlock if several instances run | E |

Phone numbers are stored in international format (`+91XXXXXXXXXX`). `notifications` records one row per message: appointment id, template name, status (`QUEUED`, `SENT`, `DELIVERED`, `READ`, `FAILED`) and the provider's message id, updated from WhatsApp delivery webhooks.