package com.company.attendance.schedules;

import com.company.attendance.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final WorkScheduleRepository scheduleRepository;
    private final ScheduleDayRepository scheduleDayRepository;
    private final EmployeeScheduleRepository employeeScheduleRepository;

    @Transactional(readOnly = true)
    public ScheduleDay getEffectiveScheduleDayForEmployee(UUID employeeId, LocalDate date, int dayOfWeek) {
        // Try employee-specific override schedule first
        EmployeeSchedule employeeSchedule = employeeScheduleRepository
            .findEffectiveSchedule(employeeId, date)
            .orElse(null);

        UUID scheduleId;
        if (employeeSchedule != null) {
            scheduleId = employeeSchedule.getSchedule().getId();
        } else {
            // Fall back to default schedule
            WorkSchedule defaultSchedule = scheduleRepository.findByDefaultScheduleTrue()
                .orElseThrow(() -> new BusinessException("No default schedule configured", 500));
            scheduleId = defaultSchedule.getId();
        }

        return scheduleDayRepository.findByScheduleIdAndDayOfWeek(scheduleId, dayOfWeek)
            .orElse(null);
    }

    @Transactional(readOnly = true)
    public ScheduleDay getScheduleDayByScheduleAndDayOfWeek(UUID scheduleId, int dayOfWeek) {
        return scheduleDayRepository.findByScheduleIdAndDayOfWeek(scheduleId, dayOfWeek)
            .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<WorkSchedule> getAllSchedules() {
        return scheduleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public WorkSchedule getScheduleById(UUID id) {
        return scheduleRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Schedule not found", 404));
    }
}
