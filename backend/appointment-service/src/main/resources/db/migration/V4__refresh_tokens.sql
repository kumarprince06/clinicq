-- ADR-013: refresh tokens, rotated on every use. Only the SHA-256 hash of a token is stored.
CREATE TABLE refresh_tokens (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (id),
    family_id   UUID         NOT NULL,                       -- one login; rotation keeps it, reuse revokes all of it
    clinic_id   BIGINT       REFERENCES clinics (id),        -- clinic of the paired access token; NULL = account token
    token_hash  VARCHAR(64)  NOT NULL,                       -- SHA-256 hex; the token itself is never stored
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,                                 -- set when exchanged for a new one
    revoked_at  TIMESTAMPTZ,                                 -- set on logout or when reuse is detected
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash)    -- look a token up by its hash
);
CREATE INDEX ix_refresh_tokens_family ON refresh_tokens (family_id);   -- revoke a whole login at once