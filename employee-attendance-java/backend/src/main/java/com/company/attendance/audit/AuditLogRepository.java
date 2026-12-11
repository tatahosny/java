package com.company.attendance.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findAllByOrderByOccurredAtDesc(Pageable pageable);
    Page<AuditLog> findByUserIdOrderByOccurredAtDesc(UUID userId, Pageable pageable);
    Page<AuditLog> findByEntityTypeAndEntityIdOrderByOccurredAtDesc(
        String entityType, UUID entityId, Pageable pageable);

    @Query("""
        SELECT al FROM AuditLog al
        WHERE (:userId IS NULL OR al.userId = :userId)
        AND (:entityType IS NULL OR al.entityType = :entityType)
        AND (:action IS NULL OR al.action = :action)
        AND (:from IS NULL OR al.occurredAt >= :from)
        AND (:to IS NULL OR al.occurredAt <= :to)
        ORDER BY al.occurredAt DESC
    """)
    Page<AuditLog> search(
        @Param("userId") UUID userId,
        @Param("entityType") String entityType,
        @Param("action") String action,
        @Param("from") Instant from,
        @Param("to") Instant to,
        Pageable pageable);
}
