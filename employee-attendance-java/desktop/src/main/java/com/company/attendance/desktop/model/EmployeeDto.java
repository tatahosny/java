package com.company.attendance.desktop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public class EmployeeDto {
    private UUID id;
    private String employeeCode;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private DepartmentDto department;
    private JobTitleDto jobTitle;
    private LocalDate hireDate;
    private boolean active;
    private int monthlyAbsenceAllowance;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public DepartmentDto getDepartment() { return department; }
    public void setDepartment(DepartmentDto department) { this.department = department; }
    public JobTitleDto getJobTitle() { return jobTitle; }
    public void setJobTitle(JobTitleDto jobTitle) { this.jobTitle = jobTitle; }
    public LocalDate getHireDate() { return hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getMonthlyAbsenceAllowance() { return monthlyAbsenceAllowance; }
    public void setMonthlyAbsenceAllowance(int monthlyAbsenceAllowance) { this.monthlyAbsenceAllowance = monthlyAbsenceAllowance; }

    @Override
    public String toString() {
        return fullName + " (" + employeeCode + ")";
    }
}
