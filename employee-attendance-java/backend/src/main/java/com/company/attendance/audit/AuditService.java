package com.company.attendance.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(UUID userId, String action, String entityType, UUID entityId,
                    Object before, Object after, String ipAddress, String description) {
        try {
            AuditLog entry = new AuditLog();
            entry.setUserId(userId);
            entry.setAction(action);
            entry.setEntityType(entityType);
            entry.setEntityId(entityId);
            if (before != null) entry.setBeforeValue(toJson(before));
            if (after != null) entry.setAfterValue(toJson(after));
            entry.setIpAddress(ipAddress);
            entry.setDescription(description);
            auditLogRepository.save(entry);
        } catch (Exception e) {
            log.error("Failed to write audit log: {}", e.getMessage());
        }
    }

    public void log(UUID userId, String action, String entityType, UUID entityId, Object before, String description) {
        log(userId, action, entityType, entityId, before, null, null, description);
    }

    private JsonNode toJson(Object obj) {
        try {
            if (obj instanceof String s) {
                return objectMapper.readTree(s);
            }
            return objectMapper.valueToTree(obj);
        } catch (Exception e) {
            return objectMapper.getNodeFactory().textNode(String.valueOf(obj));
        }
    }
}
