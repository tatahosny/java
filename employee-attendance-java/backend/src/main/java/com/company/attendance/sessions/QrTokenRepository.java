package com.company.attendance.sessions;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QrTokenRepository extends JpaRepository<QrToken, UUID> {

    Optional<QrToken> findByNonce(String nonce);

    @Modifying
    @Query("UPDATE QrToken qt SET qt.invalidated = TRUE WHERE qt.session.id = :sessionId AND qt.invalidated = FALSE")
    void invalidateBySessionId(@Param("sessionId") UUID sessionId);

    List<QrToken> findBySessionIdAndInvalidatedFalse(UUID sessionId);
}
