package com.clinicq.appointment.identity.repository;

import com.clinicq.appointment.identity.entity.AccountToken;
import com.clinicq.appointment.identity.enums.TokenPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {

    /** Look a link up by the hash of the token that arrived (the token itself is never stored). */
    Optional<AccountToken> findByTokenHash(String tokenHash);

    /** Resend or re-invite: the person's previous unused links stop working. Returns how many were deleted. */
    @Modifying
    @Query("delete from AccountToken t where t.user.id = :userId and t.purpose = :purpose and t.usedAt is null")
    int deleteUnused(@Param("userId") Long userId, @Param("purpose") TokenPurpose purpose);
}
