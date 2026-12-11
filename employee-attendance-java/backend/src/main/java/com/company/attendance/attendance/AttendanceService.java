package com.company.attendance.attendance;

import com.company.attendance.audit.AuditService;
import com.company.attendance.common.BusinessException;
import com.company.attendance.employees.Employee;
import com.company.attendance.employees.EmployeeRepository;
import com.company.attendance.schedules.ScheduleDay;
import com.company.attendance.schedules.ScheduleService;
import com.company.attendance.security.PermissionChecker;
import com.company.attendance.sessions.AttendanceSession;
import com.company.attendance.sessions.QrService;
import com.company.attendance.sessions.QrUsedNonceRepository;
import com.company.attendance.sessions.SessionRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRecordRepository recordRepository;
    private final AttendanceEventRepository eventRepository;
    private final EmployeeRepository employeeRepository;
    private final SessionRepository sessionRepository;
    private final QrService qrService;
    private final QrUsedNonceRepository usedNonceRepository;
    private final ScheduleService scheduleService;
    private final AttendanceCalculationEngine calculationEngine;
    private final AuditService auditService;
    private final PermissionChecker permissionChecker;

    /**
     * Process a QR scan for check-in or check-out.
     * Employee identity is taken from the authenticated session — never from request body.
     */
    @Transactional
    public ScanResult processScan(String qrToken, UUID authenticatedUserId, String ipAddress) {
        // Resolve employee from authenticated user
        Employee employee = employeeRepository.findByUserId(authenticatedUserId)
            .orElseThrow(() -> new BusinessException("No employee profile found for this account.", 403));

        if (!employee.isActive()) {
            throw new BusinessException("Your employee account is inactive.", 403);
        }

        // Validate QR token
        QrService.QrValidationResult validationResult =
            qrService.validateQrToken(qrToken, employee.getId());

        AttendanceSession session = validationResult.getSession();
        String nonce = validationResult.getNonce();

        // Replay protection: check if this nonce was already used by this employee
        if (usedNonceRepository.existsByNonceAndEmployeeId(nonce, employee.getId())) {
            throw new BusinessException("This QR code was already used. Please wait for the next QR code.", 400);
        }

        // Determine if this is check-in or check-out
        LocalDate today = session.getSessionDate();
        Optional<AttendanceRecord> existingRecord =
            recordRepository.findByEmployeeIdAndAttendanceDate(employee.getId(), today);

        AttendanceEvent.EventType eventType;
        String message;

        if (existingRecord.isEmpty() || existingRecord.get().getCheckInTime() == null) {
            // This is a CHECK-IN
            eventType = AttendanceEvent.EventType.CHECK_IN;
            message = processCheckIn(employee, session, nonce, today, ipAddress);
        } else if (existingRecord.get().getCheckOutTime() == null) {
            // This is a CHECK-OUT
            eventType = AttendanceEvent.EventType.CHECK_OUT;
            message = processCheckOut(employee, session, nonce,
                existingRecord.get(), ipAddress);
        } else {
            throw new BusinessException("تم تسجيل حضورك وانصرافك اليوم بالفعل، لا يمكن تسجيل الدخول مرة أخرى.", 400);
        }

        // Mark nonce as used (replay protection)
        qrService.markNonceUsed(nonce, session, employee);

        return ScanResult.builder()
            .success(true)
            .message(message)
            .eventType(eventType)
            .employeeId(employee.getId())
            .employeeName(employee.getFullName())
            .sessionId(session.getId())
            .build();
    }

    private String processCheckIn(Employee employee, AttendanceSession session,
                                   String nonce, LocalDate date, String ipAddress) {
        Instant now = Instant.now();
        Instant sessionStart = session.getStartedAt() != null ? session.getStartedAt() : now;
        long minutesSinceStart = Math.max(0, Duration.between(sessionStart, now).toMinutes());

        if (session.getAbsentCutoffMinutes() > 0 && minutesSinceStart > session.getAbsentCutoffMinutes()) {
            throw new BusinessException(
                "انتهت مهلة تسجيل الحضور لهذه الجلسة (" + session.getAbsentCutoffMinutes() + " دقيقة)، لم يتم احتساب حضورك.",
                400);
        }

        boolean isLate = minutesSinceStart > session.getGraceMinutes();
        int lateMinutes = isLate ? (int) (minutesSinceStart - session.getGraceMinutes()) : 0;

        // Create attendance record
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployee(employee);
        record.setAttendanceDate(date);
        record.setSession(session);
        record.setCheckInTime(now);
        record.setScheduledStart(LocalTime.ofInstant(sessionStart, ZoneId.systemDefault()));
        record.setScheduledEnd(LocalTime.ofInstant(sessionStart.plus(Duration.ofMinutes(session.getWorkDurationMinutes())), ZoneId.systemDefault()));
        record.setScheduledMinutes(session.getWorkDurationMinutes());
        record.setLate(isLate);
        record.setLateMinutes(lateMinutes);
        record.setStatus(isLate ? AttendanceRecord.AttendanceStatus.LATE : AttendanceRecord.AttendanceStatus.PRESENT);
        record.setMissingCheckout(true); // Will be cleared on checkout
        recordRepository.save(record);

        // Create event
        createEvent(record, employee, session, AttendanceEvent.EventType.CHECK_IN, now, nonce, ipAddress);

        auditService.log(employee.getUser().getId(), "CHECK_IN", "ATTENDANCE_RECORD",
            record.getId(), null, null, ipAddress,
            "Check-in recorded for " + employee.getFullName());

        return isLate
            ? "تم تسجيل الحضور مع تأخير " + lateMinutes + " دقيقة."
            : "تم تسجيل الحضور بنجاح. أهلاً بك!";
    }

    private String processCheckOut(Employee employee, AttendanceSession session,
                                    String nonce, AttendanceRecord record, String ipAddress) {
        Instant now = Instant.now();
        Instant sessionStart = session.getStartedAt() != null ? session.getStartedAt() : record.getCheckInTime();
        Instant expectedEnd = sessionStart.plus(Duration.ofMinutes(session.getWorkDurationMinutes()));

        int actualMinutes = (int) Math.max(0, Duration.between(record.getCheckInTime(), now).toMinutes());
        int earlyMinutes = now.isBefore(expectedEnd) ? (int) Duration.between(now, expectedEnd).toMinutes() : 0;
        boolean isEarly = earlyMinutes > 0;
        int overtimeMinutes = now.isAfter(expectedEnd) ? (int) Duration.between(expectedEnd, now).toMinutes() : 0;

        AttendanceRecord.AttendanceStatus finalStatus =
            (record.isLate() && isEarly) ? AttendanceRecord.AttendanceStatus.LATE_AND_EARLY
            : record.isLate() ? AttendanceRecord.AttendanceStatus.LATE
            : isEarly ? AttendanceRecord.AttendanceStatus.EARLY_DEPARTURE
            : AttendanceRecord.AttendanceStatus.PRESENT;

        record.setCheckOutTime(now);
        record.setMissingCheckout(false);
        record.setActualMinutesWorked(actualMinutes);
        record.setEarlyDeparture(isEarly);
        record.setEarlyDepartureMinutes(earlyMinutes);
        record.setOvertimeMinutes(overtimeMinutes);
        record.setStatus(finalStatus);
        recordRepository.save(record);

        // Create event
        createEvent(record, employee, session, AttendanceEvent.EventType.CHECK_OUT, now, nonce, ipAddress);

        auditService.log(employee.getUser().getId(), "CHECK_OUT", "ATTENDANCE_RECORD",
            record.getId(), null, null, ipAddress,
            "Check-out recorded for " + employee.getFullName());

        return isEarly
            ? "تم تسجيل الانصراف المبكر قبل الموعد بـ " + earlyMinutes + " دقيقة."
            : "تم تسجيل الانصراف بنجاح. نتمنى لك يوماً سعيداً!";
    }

    private void applyCalculation(AttendanceRecord record,
                                   AttendanceCalculationEngine.AttendanceCalculationResult calc) {
        record.setStatus(calc.getStatus());
        record.setLate(calc.isLate());
        record.setLateMinutes(calc.getLateMinutes());
        record.setEarlyDeparture(calc.isEarlyDeparture());
        record.setEarlyDepartureMinutes(calc.getEarlyDepartureMinutes());
        record.setOvertimeMinutes(calc.getOvertimeMinutes());
        record.setActualMinutesWorked(calc.getActualMinutesWorked());
        record.setScheduledMinutes(calc.getScheduledMinutes());
    }

    private void createEvent(AttendanceRecord record, Employee employee,
                              AttendanceSession session, AttendanceEvent.EventType type,
                              Instant eventTime, String nonce, String ipAddress) {
        AttendanceEvent event = new AttendanceEvent();
        event.setAttendanceRecord(record);
        event.setEmployee(employee);
        event.setSession(session);
        event.setEventType(type);
        event.setEventTime(eventTime);
        event.setQrTokenNonce(nonce);
        event.setSource(AttendanceEvent.EventSource.QR);
        event.setIpAddress(ipAddress);
        eventRepository.save(event);
    }

    private ScheduleDay getScheduleDay(Employee employee, AttendanceSession session, LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        int dayIndex = dayOfWeek.getValue() % 7; // 0=Sunday, 1=Monday ... 6=Saturday

        // Try employee-specific schedule first
        try {
            return scheduleService.getEffectiveScheduleDayForEmployee(
                employee.getId(), date, dayIndex);
        } catch (Exception e) {
            // Fall back to session schedule if configured
            if (session.getSchedule() != null) {
                return scheduleService.getScheduleDayByScheduleAndDayOfWeek(
                    session.getSchedule().getId(), dayIndex);
            }
            return null;
        }
    }

    @Transactional(readOnly = true)
    public Page<AttendanceRecord> getAttendanceRecords(
            UUID employeeId, LocalDate from, LocalDate to,
            UUID departmentId, AttendanceRecord.AttendanceStatus status,
            Pageable pageable) {
        permissionChecker.requirePermission("attendance.view");
        Specification<AttendanceRecord> spec = (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                var empFetch = root.fetch("employee", JoinType.LEFT);
                empFetch.fetch("department", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (employeeId != null) {
                predicates.add(cb.equal(root.get("employee").get("id"), employeeId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("attendanceDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("attendanceDate"), to));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("employee").get("department").get("id"), departmentId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return recordRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public AttendanceRecord getMyRecord(UUID authenticatedUserId, LocalDate date) {
        Employee employee = employeeRepository.findByUserId(authenticatedUserId)
            .orElseThrow(() -> new BusinessException("Employee profile not found", 404));
        return recordRepository.findByEmployeeIdAndAttendanceDate(employee.getId(), date)
            .orElseThrow(() -> new BusinessException("No attendance record for this date", 404));
    }

    @Transactional
    public AttendanceRecord correctAttendance(UUID recordId, AttendanceRecord.AttendanceStatus status, String reason) {
        permissionChecker.requirePermission("attendance.edit");
        AttendanceRecord record = recordRepository.findById(recordId)
            .orElseThrow(() -> new BusinessException("Attendance record not found", 404));
        record.setStatus(status);
        record.setManuallyCorrected(true);
        record.setCorrectionReason(reason);
        record = recordRepository.save(record);
        auditService.log(permissionChecker.getCurrentUserId(), "ATTENDANCE_CORRECTED",
            "ATTENDANCE_RECORD", record.getId(), null, null, null,
            "Status corrected to " + status + (reason != null ? ": " + reason : ""));
        return record;
    }

    @Transactional
    public void deleteAttendance(UUID recordId) {
        permissionChecker.requirePermission("attendance.delete");
        AttendanceRecord record = recordRepository.findById(recordId)
            .orElseThrow(() -> new BusinessException("Attendance record not found", 404));
        recordRepository.delete(record);
        auditService.log(permissionChecker.getCurrentUserId(), "ATTENDANCE_DELETED",
            "ATTENDANCE_RECORD", recordId, null, null, null,
            "Deleted attendance record for date " + record.getAttendanceDate());
    }

    @lombok.Builder
    @lombok.Data
    public static class ScanResult {
        private boolean success;
        private String message;
        private AttendanceEvent.EventType eventType;
        private UUID employeeId;
        private String employeeName;
        private UUID sessionId;
    }
}
