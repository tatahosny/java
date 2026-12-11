package com.company.attendance.warnings;

import com.company.attendance.attendance.AttendanceRecord;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WarningService {

    private final WarningRepository warningRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<Warning> getWarnings(UUID employeeId, Warning.Status status, Warning.WarningType type, Pageable pageable) {
        Specification<Warning> spec = (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("employee", JoinType.LEFT);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (employeeId != null) {
                predicates.add(cb.equal(root.get("employee").get("id"), employeeId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("warningType"), type));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable sorted = pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by("issuedAt").descending());
        return warningRepository.findAll(spec, sorted);
    }

    @Transactional
    public Warning issueManualWarning(UUID issuerUserId, UUID employeeId, Warning.Severity severity, String title, String description, String notes) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new BusinessException("Employee not found", "EMPLOYEE_NOT_FOUND", 404));

        UserEntity issuer = userRepository.findById(issuerUserId)
                .orElseThrow(() -> new BusinessException("Issuer user not found", "USER_NOT_FOUND", 404));

        Warning warning = new Warning();
        warning.setEmployee(employee);
        warning.setWarningType(Warning.WarningType.MANUAL);
        warning.setSeverity(severity);
        warning.setTitle(title);
        warning.setDescription(description);
        warning.setNotes(notes);
        warning.setIssuedBy(issuer);
        warning.setSystemGenerated(false);
        warning.setStatus(Warning.Status.OPEN);

        Warning saved = warningRepository.save(warning);

        auditService.log(
                issuerUserId,
                "WARNING_ISSUED",
                "Warning",
                saved.getId(),
                null,
                "Issued manual warning to " + employee.getFullName() + ": " + title
        );

        return saved;
    }

    @Transactional
    public Warning createSystemWarningIfNotExists(Employee employee, Warning.WarningType type, Warning.Severity severity, String title, String description, AttendanceRecord attendanceRecord) {
        if (attendanceRecord != null) {
            Optional<Warning> existing = warningRepository.findByEmployeeIdAndWarningTypeAndRelatedAttendanceIdAndIsSystemGeneratedTrue(
                    employee.getId(), type, attendanceRecord.getId());
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        Warning warning = new Warning();
        warning.setEmployee(employee);
        warning.setWarningType(type);
        warning.setSeverity(severity);
        warning.setTitle(title);
        warning.setDescription(description);
        warning.setRelatedAttendance(attendanceRecord);
        warning.setSystemGenerated(true);
        warning.setStatus(Warning.Status.OPEN);

        return warningRepository.save(warning);
    }

    @Transactional
    public Warning updateWarningStatus(UUID warningId, UUID actionUserId, Warning.Status newStatus, String notes) {
        Warning warning = warningRepository.findById(warningId)
                .orElseThrow(() -> new BusinessException("Warning not found", "WARNING_NOT_FOUND", 404));

        warning.setStatus(newStatus);
        if (notes != null && !notes.isBlank()) {
            warning.setNotes(notes);
        }

        Warning updated = warningRepository.save(warning);

        auditService.log(
                actionUserId,
                "WARNING_STATUS_UPDATED",
                "Warning",
                updated.getId(),
                null,
                "Warning status changed to " + newStatus.name()
        );

        return updated;
    }
}
