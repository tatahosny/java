package com.company.attendance.leaves;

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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService leaveService;
    private final PermissionChecker permissionChecker;

    @Data
    public static class SubmitLeaveDto {
        @NotNull
        private UUID leaveTypeId;
        @NotNull
        private LocalDate startDate;
        @NotNull
        private LocalDate endDate;
        @NotBlank
        private String reason;
        private String attachmentPath;
    }

    @Data
    public static class ReviewLeaveDto {
        @NotNull
        private LeaveRequest.Status decision;
        private String comment;
    }

    @GetMapping("/types")
    public ApiResponse<List<LeaveType>> getLeaveTypes() {
        return ApiResponse.ok(leaveService.getAllLeaveTypes());
    }

    @GetMapping
    public ApiResponse<PagedResponse<LeaveRequest>> getLeaves(
            @RequestParam(required = false) LeaveRequest.Status status,
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        // If user doesn't have MANAGE_LEAVES or VIEW_ATTENDANCE permission, they can only view their own
        if (!permissionChecker.hasPermission("MANAGE_LEAVES") && !permissionChecker.hasPermission("VIEW_ATTENDANCE")) {
            // Filter by own employee ID
            return ApiResponse.ok(PagedResponse.from(leaveService.getLeaveRequests(status, currentUser.getId(), PageRequest.of(page, size))));
        }

        Page<LeaveRequest> result = leaveService.getLeaveRequests(status, employeeId, PageRequest.of(page, size));
        return ApiResponse.ok(PagedResponse.from(result));
    }

    @PostMapping
    public ApiResponse<LeaveRequest> submitLeave(
            @Valid @RequestBody SubmitLeaveDto dto,
            @AuthenticationPrincipal UserPrincipal currentUser) {
        LeaveRequest request = leaveService.submitLeaveRequest(
                currentUser.getId(),
                dto.getLeaveTypeId(),
                dto.getStartDate(),
                dto.getEndDate(),
                dto.getReason(),
                dto.getAttachmentPath()
        );
        return ApiResponse.ok("Leave request submitted successfully", request);
    }

    @PostMapping("/{id}/review")
    public ApiResponse<LeaveRequest> reviewLeave(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewLeaveDto dto,
            @AuthenticationPrincipal UserPrincipal currentUser) {
        permissionChecker.requirePermission("leaves.manage");
        LeaveRequest reviewed = leaveService.reviewLeaveRequest(id, currentUser.getId(), dto.getDecision(), dto.getComment());
        return ApiResponse.ok("Leave request reviewed successfully", reviewed);
    }
}
