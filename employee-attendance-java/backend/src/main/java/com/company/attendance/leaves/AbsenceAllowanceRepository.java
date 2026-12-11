package com.company.attendance.leaves;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AbsenceAllowanceRepository extends JpaRepository<AbsenceAllowance, UUID> {
    Optional<AbsenceAllowance> findByEmployeeIdAndYearAndMonth(UUID employeeId, int year, int month);
}
