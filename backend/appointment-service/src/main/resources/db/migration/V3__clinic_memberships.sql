-- V3: Accounts and clinic access (ADR-012)
-- One user per person; staff roles move to clinic_memberships (a doctor can work at several clinics).

-- ---------- users: a person, not a job ----------
-- The old rule "patients have no clinic, staff have one" no longer applies
ALTER TABLE users DROP CONSTRAINT ck_users_clinic_by_role;
-- Dropping the column also drops its index (ix_users_clinic) and foreign key
ALTER TABLE users DROP COLUMN clinic_id;
ALTER TABLE users DROP COLUMN role;
-- Invited staff have no password until they accept the invitation
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;
-- Login lockout: 5 failures in a row → locked for 15 minutes
ALTER TABLE users ADD COLUMN failed_logins INT NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN locked_until  TIMESTAMPTZ;

-- ---------- doctors: one person can be a doctor at several clinics ----------
-- V1 declared "user_id BIGINT UNIQUE" without a name; PostgreSQL named it doctors_user_id_key
ALTER TABLE doctors DROP CONSTRAINT doctors_user_id_key;
CREATE INDEX ix_doctors_user ON doctors (user_id);   -- still needed for "my doctor rows" lookups

-- ---------- clinic_memberships: a person's job at one clinic ----------
CREATE TABLE clinic_memberships (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id),
    clinic_id   BIGINT       NOT NULL REFERENCES clinics (id),
    role        VARCHAR(20)  NOT NULL,                       -- DOCTOR, RECEPTIONIST, CLINIC_ADMIN (Java enum)
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_memberships_user_clinic UNIQUE (user_id, clinic_id)   -- one role per person per clinic
);
-- "Staff of clinic X" (the unique index already serves "clinics of user Y")
CREATE INDEX ix_memberships_clinic ON clinic_memberships (clinic_id);

-- ---------- account_tokens: one-time email links (invitations, later password resets) ----------
CREATE TABLE account_tokens (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id),
    purpose     VARCHAR(20)  NOT NULL,                       -- INVITE (later PASSWORD_RESET)
    token_hash  VARCHAR(64)  NOT NULL,                       -- SHA-256 hex of the token; the token is never stored
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,                                 -- set when the password is set
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_account_tokens_hash UNIQUE (token_hash)    -- look up a link by its hash
);
-- "Cancel this user's previous invitation" when resending
CREATE INDEX ix_account_tokens_user_purpose ON account_tokens (user_id, purpose);

-- ---------- clinic_role_permissions: what each role may do at one clinic ----------
CREATE TABLE clinic_role_permissions (
    clinic_id   BIGINT       NOT NULL REFERENCES clinics (id),
    role        VARCHAR(20)  NOT NULL,                       -- DOCTOR or RECEPTIONIST; CLINIC_ADMIN has no rows
    permission  VARCHAR(40)  NOT NULL,                       -- a value of the Permission enum
    CONSTRAINT pk_clinic_role_permissions PRIMARY KEY (clinic_id, role, permission)
);