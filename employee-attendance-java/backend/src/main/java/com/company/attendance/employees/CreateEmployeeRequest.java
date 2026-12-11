package com.company.attendance.employees;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class CreateEmployeeRequest {
    @NotBlank
    private String fullName;
    @NotBlank
    private String username;
    @NotBlank
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;
    private String email;
    private String phone;
    private String address;
    private UUID departmentId;
    private UUID jobTitleId;
    private LocalDate hireDate;
    private Integer monthlyAbsenceAllowance;
}
