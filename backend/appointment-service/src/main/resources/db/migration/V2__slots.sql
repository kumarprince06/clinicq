-- V2: Slots
-- Bookable time slots generated from each doctor's weekly schedule.
-- A slot exists before it can be booked: patients can book it only after released_at.

CREATE TABLE slots (
    id                      BIGSERIAL       PRIMARY KEY,
    clinic_id               BIGINT          NOT NULL,
    doctor_id               BIGINT          NOT NULL,
    starts_at               TIMESTAMPTZ     NOT NULL,
    ends_at                 TIMESTAMPTZ     NOT NULL,
    status                  varchar(20)     NOT NULL default 'AVAILABLE',
    released_at             TIMESTAMPTZ     NOT NULL,
    created_at              TIMESTAMPTZ     NOT NULL default now()

     CONSTRAINT ck_slots_times CHECK (starts_at < ends_at),
        -- One slot per doctor per start time: makes generation idempotent (ON CONFLICT DO NOTHING)
        -- and its index serves "slots of doctor X between two times"
        CONSTRAINT uq_slots_doctor_start UNIQUE (doctor_id, starts_at),
        -- Composite FK: a slot can't claim a different clinic than its doctor's
        CONSTRAINT fk_slots_doctor FOREIGN KEY (doctor_id, clinic_id) REFERENCES doctors (id, clinic_id)
);
