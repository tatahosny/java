package com.company.attendance.leaves;

import com.company.attendance.attendance.AttendanceRecord;
import com.company.attendance.attendance.AttendanceRecordRepository;
import com.company.attendance.audit.AuditService;
import com.company.attendance.common.BusinessException;
import com.company.attendance.employees.Employee;
import com.company.attendance.employees.EmployeeRepository;
import com.company.attendance.employees.UserEntity;
import com.company.attendance.employees.UserRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final AbsenceAllowanceRepository absenceAllowanceRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<LeaveType> getAllLeaveTypes() {
        return leaveTypeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<LeaveRequest> getLeaveRequests(LeaveRequest.Status status, UUID employeeId, Pageable pageable) {
        Specification<LeaveRequest> spec = (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("employee", JoinType.LEFT);
                root.fetch("leaveType", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (employeeId != null) {
                predicates.add(cb.equal(root.get("employee").get("id"), employeeId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable sorted = pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("submittedAt").descending());
        return leaveRequestRepository.findAll(spec, sorted);
    }

    @Transactional
    public LeaveRequest submitLeaveRequest(UUID employeeUserId, UUID leaveTypeId, LocalDate startDate, LocalDate endDate, String reason, String attachmentPath) {
        Employee employee = employeeRepository.findByUserId(employeeUserId)
                .orElseThrow(() -> new BusinessException("Employee profile not found for user: " + employeeUserId, "EMPLOYEE_NOT_FOUND", 404));

        if (endDate.isBefore(startDate)) {
            throw new BusinessException("End date cannot be before start date", "INVALID_DATE_RANGE", 400);
        }

        LeaveType leaveType = leaveTypeRepository.findById(leaveTypeId)
                .orElseThrow(() -> new BusinessException("Leave type not found", "LEAVE_TYPE_NOT_FOUND", 404));

        if (!leaveType.isActive()) {
            throw new BusinessException("Selected leave type is not active", "LEAVE_TYPE_INACTIVE", 400);
        }

        int totalDays = (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;

        LeaveRequest request = new LeaveRequest();
        request.setEmployee(employee);
        request.setLeaveType(leaveType);
        request.setStartDate(startDate);
        request.setEndDate(endDate);
        request.setTotalDays(totalDays);
        request.setReason(reason);
        request.setAttachmentPath(attachmentPath);
        request.setStatus(LeaveRequest.Status.PENDING);

        LeaveRequest saved = leaveRequestRepository.save(request);

        auditService.log(
                employee.getUser().getId(),
                "LEAVE_REQUEST_SUBMITTED",
                "LeaveRequest",
                saved.getId(),
                null,
                "Submitted leave request for " + totalDays + " day(s)"
        );

        return saved;
    }

    @Transactional
    public LeaveRequest reviewLeaveRequest(UUID requestId, UUID reviewerUserId, LeaveRequest.Status decision, String comment) {
        if (decision != LeaveRequest.Status.APPROVED && decision != LeaveRequest.Status.REJECTED) {
            throw new BusinessException("Decision must be either APPROVED or REJECTED", "INVALID_DECISION", 400);
        }

        LeaveRequest request = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new BusinessException("Leave request not found", "LEAVE_REQUEST_NOT_FOUND", 404));

        if (request.getStatus() != LeaveRequest.Status.PENDING) {
            throw new BusinessException("Only pending requests can be reviewed", "INVALID_REQUEST_STATUS", 400);
        }

        UserEntity reviewer = userRepository.findById(reviewerUserId)
                .orElseThrow(() -> new BusinessException("Reviewer user not found", "USER_NOT_FOUND", 404));

        request.setStatus(decision);
        request.setReviewedBy(reviewer);
        request.setReviewedAt(Instant.now());
        request.setReviewerComment(comment);

        LeaveRequest updated = leaveRequestRepository.save(request);

        // If approved, update attendance records within date range to APPROVED_LEAVE
        if (decision == LeaveRequest.Status.APPROVED) {
            LocalDate curr = request.getStartDate();
            while (!curr.isAfter(request.getEndDate())) {
                LocalDate date = curr;
                AttendanceRecord record = attendanceRecordRepository.findByEmployeeIdAndAttendanceDate(request.getEmployee().getId(), date)
                        .orElseGet(() -> {
                            AttendanceRecord r = new AttendanceRecord();
                            r.setEmployee(request.getEmployee());
                            r.setAttendanceDate(date);
                            return r;
                        });

                record.setStatus(AttendanceRecord.AttendanceStatus.APPROVED_LEAVE);
                record.setNotes("Approved leave: " + request.getLeaveType().getName());
                attendanceRecordRepository.save(record);

                curr = curr.plusDays(1);
            }

            // Deduct from absence allowance if applicable
            updateAbsenceAllowance(request.getEmployee(), request.getStartDate(), request.getTotalDays());
        }

        auditService.log(
                reviewerUserId,
                "LEAVE_REQUEST_REVIEWED",
                "LeaveRequest",
                updated.getId(),
                null,
                "Leave request " + decision.name() + " with comment: " + comment
        );

        return updated;
    }

    private void updateAbsenceAllowance(Employee employee, LocalDate startDate, int days) {
        int year = startDate.getYear();
        int month = startDate.getMonthValue();

        AbsenceAllowance allowance = absenceAllowanceRepository.findByEmployeeIdAndYearAndMonth(employee.getId(), year, month)
                .orElseGet(() -> {
                    AbsenceAllowance a = new AbsenceAllowance();
                    a.setEmployee(employee);
                    a.setYear(year);
                    a.setMonth(month);
                    a.setAllowedDays(employee.getMonthlyAbsenceAllowance());
                    a.setRemainingDays(employee.getMonthlyAbsenceAllowance());
                    return a;
                });

        allowance.setUsedDays(allowance.getUsedDays() + days);
        allowance.setRemainingDays(Math.max(0, allowance.getAllowedDays() - allowance.getUsedDays()));
        absenceAllowanceRepository.save(allowance);
    }
}
