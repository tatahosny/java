package com.company.attendance.attendance;

import com.company.attendance.employees.Employee;
import com.company.attendance.employees.UserEntity;
import com.company.attendance.sessions.AttendanceSession;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "attendance_records",
    uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "attendance_date"}))
@EntityListeners(AuditingEntityListener.class)
public class AttendanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    private AttendanceSession session;

    @Column(name = "check_in_time")
    private Instant checkInTime;

    @Column(name = "check_out_time")
    private Instant checkOutTime;

    @Column(name = "scheduled_start")
    private LocalTime scheduledStart;

    @Column(name = "scheduled_end")
    private LocalTime scheduledEnd;

    @Column(name = "actual_minutes_worked")
    private Integer actualMinutesWorked;

    @Column(name = "scheduled_minutes")
    private Integer scheduledMinutes;

    @Column(name = "late_minutes", nullable = false)
    private int lateMinutes = 0;

    @Column(name = "early_departure_minutes", nullable = false)
    private int earlyDepartureMinutes = 0;

    @Column(name = "overtime_minutes", nullable = false)
    private int overtimeMinutes = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AttendanceStatus status = AttendanceStatus.ABSENT;

    @Column(name = "is_late", nullable = false)
    private boolean late = false;

    @Column(name = "is_early_departure", nullable = false)
    private boolean earlyDeparture = false;

    @Column(name = "has_missing_checkout", nullable = false)
    private boolean missingCheckout = false;

    @Column(name = "is_manually_corrected", nullable = false)
    private boolean manuallyCorrected = false;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrected_by")
    private UserEntity correctedBy;

    @Column(name = "correction_reason")
    private String correctionReason;

    @Column(name = "notes")
    private String notes;

    @CreatedDate
    @Column(name = "created_at", updatable = false, nullable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public enum AttendanceStatus {
        PRESENT, ABSENT, LATE, EARLY_DEPARTURE, LATE_AND_EARLY, APPROVED_LEAVE, HOLIDAY, WEEKEND
    }
}
