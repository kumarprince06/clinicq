-- V5: Phase B, fair booking (ADR-003, ADR-015)

-- 1. Holds live on the slot itself: one short conditional UPDATE claims it (ADR-003)
ALTER TABLE slots
    ADD COLUMN held_by          BIGINT       REFERENCES users (id),   -- the patient holding it, while HELD
    ADD COLUMN hold_expires_at  TIMESTAMPTZ;                          -- the hold counts only until this moment

-- "Release my previous hold" and the expiry job look holds up by these
CREATE INDEX ix_slots_held_by       ON slots (held_by)         WHERE held_by IS NOT NULL;
CREATE INDEX ix_slots_hold_expires  ON slots (hold_expires_at) WHERE hold_expires_at IS NOT NULL;

-- 2. Appointments: a confirmed booking of one slot by one patient
CREATE TABLE appointments (
    id            BIGSERIAL    PRIMARY KEY,
    clinic_id     BIGINT       NOT NULL REFERENCES clinics (id),
    doctor_id     BIGINT       NOT NULL,
    slot_id       BIGINT       NOT NULL REFERENCES slots (id),
    patient_id    BIGINT       NOT NULL REFERENCES users (id),
    starts_at     TIMESTAMPTZ  NOT NULL,      -- copied from the slot: the booking rules and "my appointments" query by it
    status        VARCHAR(16)  NOT NULL,      -- BOOKED, CHECKED_IN, COMPLETED, CANCELLED, NO_SHOW
    source        VARCHAR(10)  NOT NULL,      -- BOOKING or WAITLIST
    payment_mode  VARCHAR(14)  NOT NULL,      -- PAY_AT_CLINIC for now (ADR-015)
    cancelled_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id, clinic_id) REFERENCES doctors (id, clinic_id)
);

-- The last safety net (ADR-003): at most ONE live appointment per slot, even if application code has a bug.
-- Cancelled and no-show rows stay as history, so they don't count.
CREATE UNIQUE INDEX uq_appointments_live_slot ON appointments (slot_id)
    WHERE status NOT IN ('CANCELLED', 'NO_SHOW');

-- Booking rules (1 per doctor per day, 3 upcoming) and GET /me/appointments
CREATE INDEX ix_appointments_patient_starts ON appointments (patient_id, starts_at);

-- 3. Idempotency: the first response to (user, key) is stored and replayed on retries
CREATE TABLE idempotency_keys (
    id               BIGSERIAL    PRIMARY KEY,
    user_id          BIGINT       NOT NULL REFERENCES users (id),
    idem_key         VARCHAR(64)  NOT NULL,
    request_hash     VARCHAR(64)  NOT NULL,   -- SHA-256 of method + path + body: same key, different request → 422
    response_status  INT          NOT NULL,
    response_body    TEXT         NOT NULL,   -- the JSON we sent the first time
    expires_at       TIMESTAMPTZ  NOT NULL,   -- kept 24 hours
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_idempotency_user_key UNIQUE (user_id, idem_key)
);