package com.company.attendance.notifications;

import com.company.attendance.common.BusinessException;
import com.company.attendance.employees.UserEntity;
import com.company.attendance.employees.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository recipientRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<NotificationRecipient> getUserNotifications(UUID userId, Boolean isRead, Pageable pageable) {
        return recipientRepository.findByUserId(userId, isRead, pageable);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {
        return recipientRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public Notification sendNotification(String title, String message, String type, Notification.Priority priority,
                                         String relatedEntityType, UUID relatedEntityId, Collection<UUID> recipientUserIds) {
        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setPriority(priority != null ? priority : Notification.Priority.NORMAL);
        notification.setRelatedEntityType(relatedEntityType);
        notification.setRelatedEntityId(relatedEntityId);

        Notification saved = notificationRepository.save(notification);

        if (recipientUserIds != null && !recipientUserIds.isEmpty()) {
            List<UserEntity> users = userRepository.findAllById(recipientUserIds);
            for (UserEntity user : users) {
                NotificationRecipient nr = new NotificationRecipient();
                nr.setNotification(saved);
                nr.setUser(user);
                nr.setRead(false);
                recipientRepository.save(nr);
            }
        }

        return saved;
    }

    @Transactional
    public void markAsRead(UUID notificationId, UUID userId) {
        NotificationRecipient nr = recipientRepository.findByNotificationIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new BusinessException("Notification recipient entry not found", "NOT_FOUND", 404));

        if (!nr.isRead()) {
            nr.setRead(true);
            nr.setReadAt(Instant.now());
            recipientRepository.save(nr);
        }
    }

    @Transactional
    public void markAllAsRead(UUID userId) {
        recipientRepository.markAllAsRead(userId, Instant.now());
    }
}
