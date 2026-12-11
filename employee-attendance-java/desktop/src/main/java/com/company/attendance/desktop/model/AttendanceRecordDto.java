package com.company.attendance.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AttendanceRecordDto {
    private UUID id;
    private EmployeeDto employee;
    private LocalDate attendanceDate;
    private Instant checkInTime;
    private Instant checkOutTime;
    private LocalTime scheduledStart;
    private LocalTime scheduledEnd;
    private Integer actualMinutesWorked;
    private Integer scheduledMinutes;
    private int lateMinutes;
    private int earlyDepartureMinutes;
    private int overtimeMinutes;
    private String status;
    private boolean late;
    private boolean earlyDeparture;
    private boolean missingCheckout;
    private boolean manuallyCorrected;
    private String correctionReason;
    private String notes;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public EmployeeDto getEmployee() { return employee; }
    public void setEmployee(EmployeeDto employee) { this.employee = employee; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public void setAttendanceDate(LocalDate attendanceDate) { this.attendanceDate = attendanceDate; }
    public Instant getCheckInTime() { return checkInTime; }
    public void setCheckInTime(Instant checkInTime) { this.checkInTime = checkInTime; }
    public Instant getCheckOutTime() { return checkOutTime; }
    public void setCheckOutTime(Instant checkOutTime) { this.checkOutTime = checkOutTime; }
    public LocalTime getScheduledStart() { return scheduledStart; }
    public void setScheduledStart(LocalTime scheduledStart) { this.scheduledStart = scheduledStart; }
    public LocalTime getScheduledEnd() { return scheduledEnd; }
    public void setScheduledEnd(LocalTime scheduledEnd) { this.scheduledEnd = scheduledEnd; }
    public Integer getActualMinutesWorked() { return actualMinutesWorked; }
    public void setActualMinutesWorked(Integer actualMinutesWorked) { this.actualMinutesWorked = actualMinutesWorked; }
    public Integer getScheduledMinutes() { return scheduledMinutes; }
    public void setScheduledMinutes(Integer scheduledMinutes) { this.scheduledMinutes = scheduledMinutes; }
    public int getLateMinutes() { return lateMinutes; }
    public void setLateMinutes(int lateMinutes) { this.lateMinutes = lateMinutes; }
    public int getEarlyDepartureMinutes() { return earlyDepartureMinutes; }
    public void setEarlyDepartureMinutes(int earlyDepartureMinutes) { this.earlyDepartureMinutes = earlyDepartureMinutes; }
    public int getOvertimeMinutes() { return overtimeMinutes; }
    public void setOvertimeMinutes(int overtimeMinutes) { this.overtimeMinutes = overtimeMinutes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isLate() { return late; }
    public void setLate(boolean late) { this.late = late; }
    public boolean isEarlyDeparture() { return earlyDeparture; }
    public void setEarlyDeparture(boolean earlyDeparture) { this.earlyDeparture = earlyDeparture; }
    public boolean isMissingCheckout() { return missingCheckout; }
    public void setMissingCheckout(boolean missingCheckout) { this.missingCheckout = missingCheckout; }
    public boolean isManuallyCorrected() { return manuallyCorrected; }
    public void setManuallyCorrected(boolean manuallyCorrected) { this.manuallyCorrected = manuallyCorrected; }
    public String getCorrectionReason() { return correctionReason; }
    public void setCorrectionReason(String correctionReason) { this.correctionReason = correctionReason; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
