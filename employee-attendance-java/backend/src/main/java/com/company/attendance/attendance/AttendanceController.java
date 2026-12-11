package com.company.attendance.attendance;

import com.company.attendance.common.ApiResponse;
import com.company.attendance.common.PagedResponse;
import com.company.attendance.security.PermissionChecker;
import com.company.attendance.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final PermissionChecker permissionChecker;

    /**
     * QR Scan endpoint - used by the Next.js web app.
     * Employee identity is taken from the authenticated JWT, never from request body.
     */
    @PostMapping("/scan")
    public ResponseEntity<ApiResponse<AttendanceService.ScanResult>> scan(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) {
        String qrToken = body.getOrDefault("token", body.get("tokenPayload"));
        if (qrToken == null || qrToken.isBlank()) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("QR token is required", 400));
        }

        String ipAddress = getClientIp(request);
        AttendanceService.ScanResult result =
            attendanceService.processScan(qrToken, principal.getUserId(), ipAddress);

        return ResponseEntity.ok(ApiResponse.ok(result, result.getMessage()));
    }

    /**
     * Get attendance records (admin view).
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<AttendanceRecord>>> getRecords(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) AttendanceRecord.AttendanceStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        LocalDate effectiveFrom = from != null ? from : startDate;
        LocalDate effectiveTo = to != null ? to : endDate;
        var records = attendanceService.getAttendanceRecords(
            employeeId, effectiveFrom, effectiveTo, departmentId, status,
            PageRequest.of(page, size, Sort.by("attendanceDate").descending()));
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.of(records)));
    }

    /**
     * Manually correct an attendance record status.
     */
    @PutMapping("/{id}/correct")
    public ResponseEntity<ApiResponse<AttendanceRecord>> correct(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        String statusStr = body.get("status");
        if (statusStr == null || statusStr.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Status is required", 400));
        }
        AttendanceRecord.AttendanceStatus newStatus = AttendanceRecord.AttendanceStatus.valueOf(statusStr.trim());
        String reason = body.get("reason");
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.correctAttendance(id, newStatus, reason)));
    }

    /**
     * Delete an attendance record.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        attendanceService.deleteAttendance(id);
        return ResponseEntity.ok(ApiResponse.okMessage("تم حذف سجل الحضور بنجاح"));
    }

    /**
     * Get my attendance for a specific date (employee self-service).
     */
    @GetMapping("/my/{date}")
    public ResponseEntity<ApiResponse<AttendanceRecord>> getMyRecord(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal UserPrincipal principal) {
        AttendanceRecord record = attendanceService.getMyRecord(principal.getUserId(), date);
        return ResponseEntity.ok(ApiResponse.ok(record));
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
