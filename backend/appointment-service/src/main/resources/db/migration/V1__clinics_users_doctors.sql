-- V1: clinics, users and doctors (ADR-002, ADR-004).
-- Conventions: TIMESTAMPTZ values are stored in UTC; enum-like columns are plain VARCHAR,
-- with allowed values defined by Java enums (no CHECK listing values).

-- Clinics: each one is a tenant; every clinic-owned table points here.
CREATE TABLE clinics (
    id                  BIGSERIAL    PRIMARY KEY,
    name                VARCHAR(120) NOT NULL,
    area                VARCHAR(80)  NOT NULL,
    city                VARCHAR(80)  NOT NULL,
    timezone            VARCHAR(40)  NOT NULL DEFAULT 'UTC',           -- zone used to read release_time and schedules
    release_time        TIME         NOT NULL DEFAULT '08:00',          -- when slots for a new date open, in the clinic's timezone
    booking_window_days INT          NOT NULL DEFAULT 7
        CONSTRAINT ck_clinics_window CHECK (booking_window_days BETWEEN 1 AND 60),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_clinics_city_area ON clinics (city, area);             -- "clinics in Howrah, West Bengal"

-- Users: patients are platform-wide (no clinic); every other role belongs to one clinic.
-- Allowed roles come from the Role enum in code; a new role needs no migration.
CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    first_name    VARCHAR(60)  NOT NULL,
    last_name     VARCHAR(60)  NOT NULL,
    email         VARCHAR(160) NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,                               -- BCrypt hashes are 60 chars
    role          VARCHAR(20)  NOT NULL DEFAULT 'PATIENT',
    clinic_id     BIGINT       REFERENCES clinics (id),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_users_clinic_by_role CHECK (
        (role = 'PATIENT' AND clinic_id IS NULL) OR (role <> 'PATIENT' AND clinic_id IS NOT NULL)
    )
);
CREATE UNIQUE INDEX ux_users_email ON users (lower(email));            -- Asha@x.com = asha@x.com
CREATE INDEX ix_users_clinic ON users (clinic_id);                     -- Postgres doesn't index FKs for you

-- Doctors: belong to one clinic; user_id is set if the doctor has a login.
CREATE TABLE doctors (
    id                      BIGSERIAL   PRIMARY KEY,
    clinic_id               BIGINT      NOT NULL REFERENCES clinics (id),
    user_id                 BIGINT      UNIQUE REFERENCES users (id),  -- one login per doctor, optional
    first_name              VARCHAR(60) NOT NULL,
    last_name               VARCHAR(60) NOT NULL,
    specialty               VARCHAR(80) NOT NULL,
    default_consult_minutes INT         NOT NULL DEFAULT 10
        CONSTRAINT ck_doctors_consult CHECK (default_consult_minutes BETWEEN 1 AND 120),
    active                  BOOLEAN     NOT NULL DEFAULT true,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_doctors_id_clinic UNIQUE (id, clinic_id)   -- target for the (doctor_id, clinic_id) foreign keys
);
CREATE INDEX ix_doctors_clinic_specialty ON doctors (clinic_id, specialty);   -- doctor search within a clinic

-- Schedules: a doctor's weekly working blocks; slots are generated from these.
-- Times are wall-clock times in the clinic's timezone. day_of_week holds java.time.DayOfWeek names (MONDAY...).
CREATE TABLE schedules (
    id           BIGSERIAL   PRIMARY KEY,
    clinic_id    BIGINT      NOT NULL,
    doctor_id    BIGINT      NOT NULL,
    day_of_week  VARCHAR(10) NOT NULL,
    start_time   TIME        NOT NULL,
    end_time     TIME        NOT NULL,
    slot_minutes INT         NOT NULL
        CONSTRAINT ck_schedules_slot CHECK (slot_minutes BETWEEN 5 AND 120),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_schedules_times CHECK (start_time < end_time),
    CONSTRAINT fk_schedules_doctor FOREIGN KEY (doctor_id, clinic_id) REFERENCES doctors (id, clinic_id),
    CONSTRAINT uq_schedules_block UNIQUE (doctor_id, day_of_week, start_time)
);
CREATE INDEX ix_schedules_clinic ON schedules (clinic_id);
-- (doctor_id ...) lookups use uq_schedules_block, which starts with doctor_id

-- Leaves: days a doctor is unavailable; slot generation skips them, existing slots become BLOCKED.
CREATE TABLE leaves (
    id         BIGSERIAL    PRIMARY KEY,
    clinic_id  BIGINT       NOT NULL,
    doctor_id  BIGINT       NOT NULL,
    from_date  DATE         NOT NULL,
    to_date    DATE         NOT NULL,
    reason     VARCHAR(200),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_leaves_dates CHECK (from_date <= to_date),
    CONSTRAINT fk_leaves_doctor FOREIGN KEY (doctor_id, clinic_id) REFERENCES doctors (id, clinic_id)
);
CREATE INDEX ix_leaves_doctor_dates ON leaves (doctor_id, from_date);  -- "is this doctor on leave on date X?"
CREATE INDEX ix_leaves_clinic ON leaves (clinic_id);