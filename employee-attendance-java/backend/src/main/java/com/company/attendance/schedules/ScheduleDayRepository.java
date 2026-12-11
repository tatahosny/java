package com.company.attendance.schedules;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ScheduleDayRepository extends JpaRepository<ScheduleDay, UUID> {
    Optional<ScheduleDay> findByScheduleIdAndDayOfWeek(UUID scheduleId, int dayOfWeek);
}
