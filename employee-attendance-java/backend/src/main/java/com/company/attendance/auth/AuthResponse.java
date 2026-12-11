package com.company.attendance.auth;

import lombok.Builder;
import lombok.Data;

import java.util.Set;
import java.util.UUID;

@Data
@Builder
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private long expiresIn;
    private UUID userId;
    private String username;
    private Set<String> permissions;
    private EmployeeInfo employee;

    @Data
    @Builder
    public static class EmployeeInfo {
        private UUID id;
        private String employeeCode;
        private String fullName;
        private String email;
    }
}
