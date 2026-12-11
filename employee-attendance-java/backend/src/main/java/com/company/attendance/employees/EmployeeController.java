package com.company.attendance.employees;

import com.company.attendance.common.ApiResponse;
import com.company.attendance.common.PagedResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;
    private final DepartmentRepository departmentRepository;
    private final JobTitleRepository jobTitleRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Employee>>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = employeeService.searchEmployees(search, departmentId, active,
            PageRequest.of(page, size, Sort.by("fullName")));
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.of(result)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Employee>> getOne(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.getEmployee(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Employee>> create(@Valid @RequestBody CreateEmployeeRequest request) {
        return ResponseEntity.ok(ApiResponse.created(employeeService.createEmployee(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Employee>> update(
            @PathVariable UUID id,
            @RequestBody UpdateEmployeeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(employeeService.updateEmployee(id, request)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Void>> setStatus(
            @PathVariable UUID id,
            @RequestBody Map<String, Boolean> body) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        employeeService.setActiveStatus(id, active);
        return ResponseEntity.ok(ApiResponse.okMessage("Status updated"));
    }

    @GetMapping("/departments")
    public ResponseEntity<ApiResponse<List<Department>>> getDepartments() {
        return ResponseEntity.ok(ApiResponse.ok(departmentRepository.findAll()));
    }

    @GetMapping("/job-titles")
    public ResponseEntity<ApiResponse<List<JobTitle>>> getJobTitles() {
        return ResponseEntity.ok(ApiResponse.ok(jobTitleRepository.findAll()));
    }
}
