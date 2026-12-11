package com.company.attendance.employees;

import com.company.attendance.audit.AuditService;
import com.company.attendance.common.BusinessException;
import com.company.attendance.security.PermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final JobTitleRepository jobTitleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final PermissionChecker permissionChecker;

    @Transactional(readOnly = true)
    public Page<Employee> searchEmployees(String search, UUID departmentId,
                                          Boolean active, Pageable pageable) {
        permissionChecker.requirePermission("employees.view");
        String safeSearch = (search == null) ? "" : search.trim();
        return employeeRepository.searchEmployees(safeSearch, departmentId, active, pageable);
    }

    @Transactional(readOnly = true)
    public Employee getEmployee(UUID id) {
        permissionChecker.requirePermission("employees.view");
        return employeeRepository.findByIdWithDetails(id)
            .orElseThrow(() -> new BusinessException("Employee not found", 404));
    }

    @Transactional
    public Employee createEmployee(CreateEmployeeRequest request) {
        permissionChecker.requirePermission("employees.create");

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException("Username already exists", 409);
        }
        String email = (request.getEmail() != null && !request.getEmail().isBlank()) ? request.getEmail().trim() : null;
        if (email != null && employeeRepository.existsByEmail(email)) {
            throw new BusinessException("Email already in use", 409);
        }

        // Create user account
        UserEntity user = new UserEntity();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user = userRepository.save(user);

        // Generate employee code
        String empCode = generateEmployeeCode();

        // Create employee profile
        Employee employee = new Employee();
        employee.setEmployeeCode(empCode);
        employee.setUser(user);
        employee.setFullName(request.getFullName());
        employee.setEmail(email);
        employee.setPhone(request.getPhone());
        employee.setAddress(request.getAddress());
        employee.setHireDate(request.getHireDate() != null ? request.getHireDate() : LocalDate.now());
        employee.setMonthlyAbsenceAllowance(request.getMonthlyAbsenceAllowance() != null
            ? request.getMonthlyAbsenceAllowance() : 2);

        if (request.getDepartmentId() != null) {
            employee.setDepartment(departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new BusinessException("Department not found", 404)));
        }
        if (request.getJobTitleId() != null) {
            employee.setJobTitle(jobTitleRepository.findById(request.getJobTitleId())
                .orElseThrow(() -> new BusinessException("Job title not found", 404)));
        }

        employee = employeeRepository.save(employee);

        auditService.log(permissionChecker.getCurrentUserId(), "EMPLOYEE_CREATED",
            "EMPLOYEE", employee.getId(), null,
            new EmployeeAuditDto(employee), null,
            "Employee created: " + employee.getFullName());

        return employee;
    }

    @Transactional
    public Employee updateEmployee(UUID id, UpdateEmployeeRequest request) {
        permissionChecker.requirePermission("employees.edit");

        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Employee not found", 404));
        EmployeeAuditDto before = new EmployeeAuditDto(employee);

        if (request.getFullName() != null) employee.setFullName(request.getFullName());
        if (request.getEmail() != null) employee.setEmail(request.getEmail());
        if (request.getPhone() != null) employee.setPhone(request.getPhone());
        if (request.getAddress() != null) employee.setAddress(request.getAddress());
        if (request.getHireDate() != null) employee.setHireDate(request.getHireDate());
        if (request.getMonthlyAbsenceAllowance() != null)
            employee.setMonthlyAbsenceAllowance(request.getMonthlyAbsenceAllowance());
        if (request.getDepartmentId() != null) {
            employee.setDepartment(departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new BusinessException("Department not found", 404)));
        }
        if (request.getJobTitleId() != null) {
            employee.setJobTitle(jobTitleRepository.findById(request.getJobTitleId())
                .orElseThrow(() -> new BusinessException("Job title not found", 404)));
        }

        employee = employeeRepository.save(employee);

        auditService.log(permissionChecker.getCurrentUserId(), "EMPLOYEE_UPDATED",
            "EMPLOYEE", employee.getId(), before, new EmployeeAuditDto(employee),
            null, "Employee updated: " + employee.getFullName());

        return employee;
    }

    @Transactional
    public void setActiveStatus(UUID id, boolean active) {
        permissionChecker.requirePermission("employees.edit");
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Employee not found", 404));
        employee.setActive(active);
        employee.getUser().setActive(active);
        employeeRepository.save(employee);
        userRepository.save(employee.getUser());
        auditService.log(permissionChecker.getCurrentUserId(),
            active ? "EMPLOYEE_ACTIVATED" : "EMPLOYEE_DEACTIVATED",
            "EMPLOYEE", employee.getId(), null, null, null,
            (active ? "Activated" : "Deactivated") + " employee: " + employee.getFullName());
    }

    private String generateEmployeeCode() {
        long count = employeeRepository.count() + 1;
        return String.format("EMP%05d", count);
    }

    record EmployeeAuditDto(String fullName, String email, String employeeCode) {
        EmployeeAuditDto(Employee e) {
            this(e.getFullName(), e.getEmail(), e.getEmployeeCode());
        }
    }
}
