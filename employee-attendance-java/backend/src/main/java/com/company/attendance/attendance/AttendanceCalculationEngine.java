package com.company.attendance.attendance;

import com.company.attendance.schedules.ScheduleDay;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.*;

/**
 * Core attendance calculation engine.
 * Implements all attendance status rules as specified in the system requirements.
 * All calculations are based on actual timestamps and configured schedule settings.
 */
@Slf4j
@Component
public class AttendanceCalculationEngine {

    /**
     * Calculate attendance statistics for a single attendance record
     * given the employee's check-in time, check-out time, and applicable schedule day.
     */
    public AttendanceCalculationResult calculate(
            Instant checkIn,
            Instant checkOut,
            ScheduleDay scheduleDay,
            LocalDate attendanceDate,
            ZoneId zoneId) {

        if (scheduleDay == null || !scheduleDay.isWorkingDay()) {
            return AttendanceCalculationResult.builder()
                .status(AttendanceRecord.AttendanceStatus.WEEKEND)
                .build();
        }

        LocalTime scheduledStart = scheduleDay.getStartTime();
        LocalTime scheduledEnd = scheduleDay.getEndTime();
        int lateThresholdMinutes = scheduleDay.getLateThresholdMinutes();
        LocalTime earlyDepartureThreshold = scheduleDay.getEarlyDepartureThreshold();

        // Convert to local time for comparison
        LocalTime checkInLocal = checkIn != null
            ? LocalTime.from(checkIn.atZone(zoneId)) : null;
        LocalTime checkOutLocal = checkOut != null
            ? LocalTime.from(checkOut.atZone(zoneId)) : null;

        // Calculate scheduled duration in minutes
        int scheduledMinutes = (int) java.time.Duration.between(scheduledStart, scheduledEnd).toMinutes();

        // Late threshold = scheduledStart + lateThresholdMinutes
        LocalTime lateThreshold = scheduledStart.plusMinutes(lateThresholdMinutes);

        // --- Determine if late ---
        boolean isLate = false;
        int lateMinutes = 0;
        if (checkInLocal != null && checkInLocal.isAfter(lateThreshold)) {
            isLate = true;
            lateMinutes = (int) java.time.Duration.between(lateThreshold, checkInLocal).toMinutes();
        }

        // --- Determine if early departure ---
        boolean isEarlyDeparture = false;
        int earlyDepartureMinutes = 0;
        if (checkOutLocal != null && earlyDepartureThreshold != null
                && checkOutLocal.isBefore(earlyDepartureThreshold)) {
            isEarlyDeparture = true;
            earlyDepartureMinutes = (int) java.time.Duration.between(checkOutLocal, earlyDepartureThreshold).toMinutes();
        }

        // --- Determine overtime ---
        int overtimeMinutes = 0;
        if (checkOutLocal != null && checkOutLocal.isAfter(scheduledEnd)) {
            overtimeMinutes = (int) java.time.Duration.between(scheduledEnd, checkOutLocal).toMinutes();
        }

        // --- Actual working minutes ---
        Integer actualMinutesWorked = null;
        if (checkInLocal != null && checkOutLocal != null) {
            actualMinutesWorked = (int) java.time.Duration.between(checkInLocal, checkOutLocal).toMinutes();
        }

        // --- Missing checkout ---
        boolean missingCheckout = checkIn != null && checkOut == null;

        // --- Determine status ---
        AttendanceRecord.AttendanceStatus status;
        if (checkIn == null) {
            status = AttendanceRecord.AttendanceStatus.ABSENT;
        } else if (isLate && isEarlyDeparture) {
            status = AttendanceRecord.AttendanceStatus.LATE_AND_EARLY;
        } else if (isLate) {
            status = AttendanceRecord.AttendanceStatus.LATE;
        } else if (isEarlyDeparture) {
            status = AttendanceRecord.AttendanceStatus.EARLY_DEPARTURE;
        } else {
            status = AttendanceRecord.AttendanceStatus.PRESENT;
        }

        return AttendanceCalculationResult.builder()
            .status(status)
            .isLate(isLate)
            .lateMinutes(lateMinutes)
            .isEarlyDeparture(isEarlyDeparture)
            .earlyDepartureMinutes(earlyDepartureMinutes)
            .overtimeMinutes(overtimeMinutes)
            .actualMinutesWorked(actualMinutesWorked)
            .scheduledMinutes(scheduledMinutes)
            .scheduledStart(scheduledStart)
            .scheduledEnd(scheduledEnd)
            .missingCheckout(missingCheckout)
            .build();
    }

    @lombok.Builder
    @lombok.Data
    public static class AttendanceCalculationResult {
        private AttendanceRecord.AttendanceStatus status;
        private boolean isLate;
        private int lateMinutes;
        private boolean isEarlyDeparture;
        private int earlyDepartureMinutes;
        private int overtimeMinutes;
        private Integer actualMinutesWorked;
        private int scheduledMinutes;
        private LocalTime scheduledStart;
        private LocalTime scheduledEnd;
        private boolean missingCheckout;
    }
}
