package com.clinicq.appointment.common.idempotency;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

/** The idempotency_keys table (V5): the first response to each (user, key), kept 24 hours. */
@Repository
@RequiredArgsConstructor
public class IdempotencyStore {

    private final JdbcTemplate jdbc;

    public record Stored(String requestHash, int status, String body) {
    }

    public Optional<Stored> find(long userId, String key, Instant now) {
        return jdbc.query("""
                        SELECT request_hash, response_status, response_body
                          FROM idempotency_keys
                         WHERE user_id = ? AND idem_key = ? AND expires_at > ?
                        """,
                (rs, row) -> new Stored(rs.getString(1), rs.getInt(2), rs.getString(3)),
                userId, key, Timestamp.from(now)).stream().findFirst();
    }

    public void save(long userId, String key, String requestHash, int status, String body, Instant expiresAt) {
        // Two identical requests at the same moment: the first row stays. A key reused after expiry starts fresh.
        jdbc.update("""
                INSERT INTO idempotency_keys (user_id, idem_key, request_hash, response_status, response_body, expires_at)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (user_id, idem_key) DO UPDATE
                   SET request_hash = EXCLUDED.request_hash, response_status = EXCLUDED.response_status,
                       response_body = EXCLUDED.response_body, expires_at = EXCLUDED.expires_at, created_at = now()
                 WHERE idempotency_keys.expires_at <= now()
                """, userId, key, requestHash, status, body, Timestamp.from(expiresAt));
    }
}