package com.company.attendance.sessions;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionRepository extends JpaRepository<AttendanceSession, UUID> {

    Optional<AttendanceSession> findFirstByStatusOrderByCreatedAtDesc(AttendanceSession.SessionStatus status);

    List<AttendanceSession> findByStatus(AttendanceSession.SessionStatus status);

    @Query("""
        SELECT s FROM AttendanceSession s
        LEFT JOIN FETCH s.schedule
        LEFT JOIN FETCH s.createdBy
        WHERE s.status = 'ACTIVE'
        ORDER BY s.startedAt DESC
    """)
    List<AttendanceSession> findActiveSessions();

    Page<AttendanceSession> findBySessionDateBetweenOrderByCreatedAtDesc(
        LocalDate from, LocalDate to, Pageable pageable);

    @Query("""
        SELECT COUNT(ae) FROM AttendanceEvent ae
        WHERE ae.session.id = :sessionId AND ae.eventType = 'CHECK_IN'
    """)
    long countCheckInsBySessionId(@Param("sessionId") UUID sessionId);
}
