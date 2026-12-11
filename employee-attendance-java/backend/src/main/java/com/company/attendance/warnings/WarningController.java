package com.company.attendance.warnings;

import com.company.attendance.common.ApiResponse;
import com.company.attendance.common.PagedResponse;
import com.company.attendance.security.PermissionChecker;
import com.company.attendance.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/warnings")
@RequiredArgsConstructor
public class WarningController {

    private final WarningService warningService;
    private final PermissionChecker permissionChecker;

    @Data
    public static class IssueWarningDto {
        @NotNull
        private UUID employeeId;
        @NotNull
        private Warning.Severity severity;
        @NotBlank
        private String title;
        @NotBlank
        private String description;
        private String notes;
    }

    @Data
    public static class UpdateWarningStatusDto {
        @NotNull
        private Warning.Status status;
        private String notes;
    }

    @GetMapping
    public ApiResponse<PagedResponse<Warning>> getWarnings(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) Warning.Status status,
            @RequestParam(required = false) Warning.WarningType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        if (!permissionChecker.hasPermission("warnings.view")
                && !permissionChecker.hasPermission("warnings.create")
                && !permissionChecker.hasPermission("warnings.edit")
                && !permissionChecker.hasPermission("attendance.view")) {
            return ApiResponse.ok(PagedResponse.from(warningService.getWarnings(currentUser.getId(), status, type, PageRequest.of(page, size))));
        }

        Page<Warning> result = warningService.getWarnings(employeeId, status, type, PageRequest.of(page, size));
        return ApiResponse.ok(PagedResponse.from(result));
    }

    @PostMapping
    public ApiResponse<Warning> issueWarning(
            @Valid @RequestBody IssueWarningDto dto,
            @AuthenticationPrincipal UserPrincipal currentUser) {
        permissionChecker.requirePermission("warnings.create");
        Warning warning = warningService.issueManualWarning(
                currentUser.getId(),
                dto.getEmployeeId(),
                dto.getSeverity(),
                dto.getTitle(),
                dto.getDescription(),
                dto.getNotes()
        );
        return ApiResponse.ok("Warning issued successfully", warning);
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Warning> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWarningStatusDto dto,
            @AuthenticationPrincipal UserPrincipal currentUser) {
        permissionChecker.requirePermission("warnings.create");
        Warning updated = warningService.updateWarningStatus(id, currentUser.getId(), dto.getStatus(), dto.getNotes());
        return ApiResponse.ok("Warning updated successfully", updated);
    }
}
