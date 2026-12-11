package com.company.attendance.attendance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, UUID>, JpaSpecificationExecutor<AttendanceRecord> {

    Optional<AttendanceRecord> findByEmployeeIdAndAttendanceDate(UUID employeeId, LocalDate date);

    @Query("""
        SELECT ar FROM AttendanceRecord ar
        LEFT JOIN FETCH ar.employee e
        LEFT JOIN FETCH e.department
        WHERE (:employeeId IS NULL OR ar.employee.id = :employeeId)
        AND (:from IS NULL OR ar.attendanceDate >= :from)
        AND (:to IS NULL OR ar.attendanceDate <= :to)
        AND (:departmentId IS NULL OR e.department.id = :departmentId)
        AND (:status IS NULL OR ar.status = :status)
        ORDER BY ar.attendanceDate DESC, e.fullName ASC
    """)
    Page<AttendanceRecord> searchRecords(
        @Param("employeeId") UUID employeeId,
        @Param("from") LocalDate from,
        @Param("to") LocalDate to,
        @Param("departmentId") UUID departmentId,
        @Param("status") AttendanceRecord.AttendanceStatus status,
        Pageable pageable);

    @Query("""
        SELECT ar FROM AttendanceRecord ar
        WHERE ar.employee.id = :employeeId
        AND ar.attendanceDate BETWEEN :from AND :to
        ORDER BY ar.attendanceDate ASC
    """)
    List<AttendanceRecord> findByEmployeeIdAndDateRange(
        @Param("employeeId") UUID employeeId,
        @Param("from") LocalDate from,
        @Param("to") LocalDate to);

    @Query("SELECT COUNT(ar) FROM AttendanceRecord ar WHERE ar.attendanceDate = :date AND ar.status = 'PRESENT'")
    long countPresentByDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(ar) FROM AttendanceRecord ar WHERE ar.attendanceDate = :date AND ar.late = TRUE")
    long countLateByDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(ar) FROM AttendanceRecord ar WHERE ar.attendanceDate = :date AND ar.status = 'ABSENT'")
    long countAbsentByDate(@Param("date") LocalDate date);

    @Query("SELECT COUNT(ar) FROM AttendanceRecord ar WHERE ar.attendanceDate = :date AND ar.missingCheckout = TRUE")
    long countMissingCheckoutByDate(@Param("date") LocalDate date);

    @Query("""
        SELECT ar FROM AttendanceRecord ar
        WHERE ar.attendanceDate = :date AND ar.missingCheckout = TRUE
        AND ar.session.id = :sessionId
    """)
    List<AttendanceRecord> findMissingCheckoutsBySessionAndDate(
        @Param("sessionId") UUID sessionId,
        @Param("date") LocalDate date);
}
