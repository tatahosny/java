package com.company.attendance.schedules;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "schedule_days",
    uniqueConstraints = @UniqueConstraint(columnNames = {"schedule_id", "day_of_week"}))
public class ScheduleDay {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    private WorkSchedule schedule;

    @Column(name = "day_of_week", nullable = false)
    private int dayOfWeek; // 0=Sunday, 1=Monday, ..., 6=Saturday

    @Column(name = "is_working_day", nullable = false)
    private boolean workingDay = true;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "late_threshold_minutes", nullable = false)
    private int lateThresholdMinutes = 30;

    @Column(name = "early_departure_threshold")
    private LocalTime earlyDepartureThreshold;

    @Column(name = "break_duration_minutes", nullable = false)
    private int breakDurationMinutes = 0;
}
