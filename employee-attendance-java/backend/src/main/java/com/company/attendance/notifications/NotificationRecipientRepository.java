package com.company.attendance.notifications;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, UUID> {

    @Query("SELECT nr FROM NotificationRecipient nr JOIN FETCH nr.notification n " +
           "WHERE nr.user.id = :userId " +
           "AND (:isRead IS NULL OR nr.isRead = :isRead) " +
           "ORDER BY n.createdAt DESC")
    Page<NotificationRecipient> findByUserId(@Param("userId") UUID userId,
                                            @Param("isRead") Boolean isRead,
                                            Pageable pageable);

    long countByUserIdAndIsReadFalse(UUID userId);

    Optional<NotificationRecipient> findByNotificationIdAndUserId(UUID notificationId, UUID userId);

    @Modifying
    @Query("UPDATE NotificationRecipient nr SET nr.isRead = true, nr.readAt = :now " +
           "WHERE nr.user.id = :userId AND nr.isRead = false")
    void markAllAsRead(@Param("userId") UUID userId, @Param("now") Instant now);
}
