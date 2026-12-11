package com.company.attendance.leaves;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, UUID>, JpaSpecificationExecutor<LeaveRequest> {

    Page<LeaveRequest> findByEmployeeIdOrderBySubmittedAtDesc(UUID employeeId, Pageable pageable);

    @Query("SELECT lr FROM LeaveRequest lr " +
           "WHERE (:status IS NULL OR lr.status = :status) " +
           "AND (:employeeId IS NULL OR lr.employee.id = :employeeId) " +
           "ORDER BY lr.submittedAt DESC")
    Page<LeaveRequest> searchLeaves(@Param("status") LeaveRequest.Status status,
                                   @Param("employeeId") UUID employeeId,
                                   Pageable pageable);

    @Query("SELECT lr FROM LeaveRequest lr " +
           "WHERE lr.employee.id = :employeeId " +
           "AND lr.status = 'APPROVED' " +
           "AND :date BETWEEN lr.startDate AND lr.endDate")
    List<LeaveRequest> findApprovedLeaveOnDate(@Param("employeeId") UUID employeeId,
                                              @Param("date") LocalDate date);
}
