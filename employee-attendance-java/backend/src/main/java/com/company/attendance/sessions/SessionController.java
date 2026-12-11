package com.company.attendance.sessions;

import com.company.attendance.common.ApiResponse;
import com.company.attendance.common.PagedResponse;
import com.company.attendance.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping
    public ResponseEntity<ApiResponse<AttendanceSession>> create(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        String name = (String) body.get("name");
        LocalDate sessionDate = body.get("sessionDate") != null
            ? LocalDate.parse((String) body.get("sessionDate")) : LocalDate.now();
        UUID scheduleId = body.get("scheduleId") != null
            ? UUID.fromString((String) body.get("scheduleId")) : null;
        Integer graceMinutes = body.get("graceMinutes") != null
            ? Integer.valueOf(String.valueOf(body.get("graceMinutes"))) : null;
        Integer absentCutoffMinutes = body.get("absentCutoffMinutes") != null
            ? Integer.valueOf(String.valueOf(body.get("absentCutoffMinutes"))) : null;
        Integer workDurationMinutes = body.get("workDurationMinutes") != null
            ? Integer.valueOf(String.valueOf(body.get("workDurationMinutes"))) : null;

        AttendanceSession session = sessionService.createSession(
            name, sessionDate, scheduleId, principal.getUserId(),
            graceMinutes, absentCutoffMinutes, workDurationMinutes);
        return ResponseEntity.ok(ApiResponse.created(session));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<AttendanceSession>> start(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.startSession(id, principal.getUserId())));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<ApiResponse<AttendanceSession>> pause(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.pauseSession(id, principal.getUserId())));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<ApiResponse<AttendanceSession>> close(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.closeSession(id, principal.getUserId())));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<AttendanceSession>>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
            PagedResponse.of(sessionService.getSessions(date, PageRequest.of(page, size)))));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<AttendanceSession>>> getActive() {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.getActiveSessions()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AttendanceSession>> getOne(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.getSession(id)));
    }

    @GetMapping("/{id}/qr")
    public ResponseEntity<ApiResponse<QrService.QrTokenDto>> getQr(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "CHECK_IN") String mode,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.generateQrCode(id, principal.getUserId(), mode)));
    }
}
