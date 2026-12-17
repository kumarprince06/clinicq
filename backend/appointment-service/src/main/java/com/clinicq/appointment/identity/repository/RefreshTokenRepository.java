package com.clinicq.appointment.identity.repository;

import com.clinicq.appointment.identity.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String token);

    /**
     * Logout or reuse detected: every token of that login stops working
     */

    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :now where t.family_id == t.familyId and t.revoedAt  is null")
    int revokedFamily(@Param("familyId") UUID familyId, @Param("now") Instant now);
}
