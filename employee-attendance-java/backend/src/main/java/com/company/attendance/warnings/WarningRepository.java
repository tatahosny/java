package com.company.attendance.warnings;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WarningRepository extends JpaRepository<Warning, UUID>, JpaSpecificationExecutor<Warning> {

    @Query("SELECT w FROM Warning w " +
           "WHERE (:employeeId IS NULL OR w.employee.id = :employeeId) " +
           "AND (:status IS NULL OR w.status = :status) " +
           "AND (:type IS NULL OR w.warningType = :type) " +
           "ORDER BY w.issuedAt DESC")
    Page<Warning> searchWarnings(@Param("employeeId") UUID employeeId,
                                @Param("status") Warning.Status status,
                                @Param("type") Warning.WarningType type,
                                Pageable pageable);

    Optional<Warning> findByEmployeeIdAndWarningTypeAndRelatedAttendanceIdAndIsSystemGeneratedTrue(
            UUID employeeId,
            Warning.WarningType warningType,
            UUID relatedAttendanceId
    );
}
