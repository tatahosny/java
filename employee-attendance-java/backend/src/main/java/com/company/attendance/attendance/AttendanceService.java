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
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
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
            throw new BusinessException("Check-in and check-out already recorded for today.", 400);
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

        // Get applicable schedule
        ScheduleDay scheduleDay = getScheduleDay(employee, session, date);

        // Create attendance record
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployee(employee);
        record.setAttendanceDate(date);
        record.setSession(session);
        record.setCheckInTime(now);

        if (scheduleDay != null && scheduleDay.isWorkingDay()) {
            record.setScheduledStart(scheduleDay.getStartTime());
            record.setScheduledEnd(scheduleDay.getEndTime());
        }

        // Calculate current state (no checkout yet)
        AttendanceCalculationEngine.AttendanceCalculationResult calc =
            calculationEngine.calculate(now, null, scheduleDay, date, ZoneId.systemDefault());

        applyCalculation(record, calc);
        record.setMissingCheckout(true); // Will be cleared on checkout
        recordRepository.save(record);

        // Create event
        createEvent(record, employee, session, AttendanceEvent.EventType.CHECK_IN, now, nonce, ipAddress);

        auditService.log(employee.getUser().getId(), "CHECK_IN", "ATTENDANCE_RECORD",
            record.getId(), null, null, ipAddress,
            "Check-in recorded for " + employee.getFullName());

        return calc.isLate()
            ? "Check-in recorded. You are " + calc.getLateMinutes() + " minutes late."
            : "Check-in recorded successfully. Welcome!";
    }

    private String processCheckOut(Employee employee, AttendanceSession session,
                                    String nonce, AttendanceRecord record, String ipAddress) {
        Instant now = Instant.now();

        // Get applicable schedule
        ScheduleDay scheduleDay = getScheduleDay(employee, session, record.getAttendanceDate());

        record.setCheckOutTime(now);
        record.setMissingCheckout(false);

        // Recalculate with both check-in and check-out
        AttendanceCalculationEngine.AttendanceCalculationResult calc =
            calculationEngine.calculate(record.getCheckInTime(), now, scheduleDay,
                record.getAttendanceDate(), ZoneId.systemDefault());

        applyCalculation(record, calc);
        recordRepository.save(record);

        // Create event
        createEvent(record, employee, session, AttendanceEvent.EventType.CHECK_OUT, now, nonce, ipAddress);

        auditService.log(employee.getUser().getId(), "CHECK_OUT", "ATTENDANCE_RECORD",
            record.getId(), null, null, ipAddress,
            "Check-out recorded for " + employee.getFullName());

        return calc.isEarlyDeparture()
            ? "Check-out recorded. Early departure by " + calc.getEarlyDepartureMinutes() + " minutes."
            : "Check-out recorded successfully. Have a great day!";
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
        return recordRepository.searchRecords(employeeId, from, to, departmentId, status, pageable);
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
