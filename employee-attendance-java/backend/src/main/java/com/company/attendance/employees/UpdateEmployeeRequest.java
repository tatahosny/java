package com.company.attendance.employees;

import lombok.Data;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class UpdateEmployeeRequest {
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private UUID departmentId;
    private UUID jobTitleId;
    private LocalDate hireDate;
    private Integer monthlyAbsenceAllowance;
}
