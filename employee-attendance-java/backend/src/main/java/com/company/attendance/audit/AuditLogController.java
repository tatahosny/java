package com.company.attendance.audit;

import com.company.attendance.common.ApiResponse;
import com.company.attendance.common.PagedResponse;
import com.company.attendance.security.PermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;
    private final PermissionChecker permissionChecker;

    @GetMapping
    public ApiResponse<PagedResponse<AuditLog>> getAuditLogs(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {

        permissionChecker.requirePermission("audit.view");

        Page<AuditLog> result = (userId == null && action == null && entityType == null && startDate == null && endDate == null)
                ? auditLogRepository.findAllByOrderByOccurredAtDesc(PageRequest.of(page, size))
                : auditLogRepository.search(userId, entityType, action, startDate, endDate, PageRequest.of(page, size));
        return ApiResponse.ok(PagedResponse.from(result));
    }
}
