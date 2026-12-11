package com.company.attendance.reports;

import com.company.attendance.common.ApiResponse;
import com.company.attendance.security.PermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final PermissionChecker permissionChecker;

    @GetMapping("/overview")
    public ApiResponse<ReportService.AttendanceOverviewStats> getOverview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        permissionChecker.requirePermission("attendance.reports.view");
        LocalDate targetDate = date != null ? date : LocalDate.now();
        return ApiResponse.ok(reportService.getOverviewStats(targetDate));
    }

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) UUID departmentId) {

        permissionChecker.requirePermission("attendance.reports.export");

        String csvData = reportService.generateAttendanceCsv(startDate, endDate, departmentId);
        byte[] bytes = csvData.getBytes(java.nio.charset.StandardCharsets.UTF_8);

        String filename = String.format("attendance-report-%s-to-%s.csv", startDate, endDate);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }
}
