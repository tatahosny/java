package com.company.attendance.schedules;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeScheduleRepository extends JpaRepository<EmployeeSchedule, UUID> {

    @Query("""
        SELECT es FROM EmployeeSchedule es
        LEFT JOIN FETCH es.schedule
        WHERE es.employee.id = :employeeId
        AND es.effectiveFrom <= :date
        AND (es.effectiveTo IS NULL OR es.effectiveTo >= :date)
        ORDER BY es.effectiveFrom DESC
    """)
    Optional<EmployeeSchedule> findEffectiveSchedule(
        @Param("employeeId") UUID employeeId,
        @Param("date") LocalDate date);
}
