package com.company.attendance.auth;

import com.company.attendance.audit.AuditService;
import com.company.attendance.common.BusinessException;
import com.company.attendance.employees.Employee;
import com.company.attendance.employees.EmployeeRepository;
import com.company.attendance.employees.UserEntity;
import com.company.attendance.employees.UserRepository;
import com.company.attendance.permissions.UserPermissionRepository;
import com.company.attendance.security.JwtTokenProvider;
import com.company.attendance.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditService auditService;

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String ipAddress = getClientIp(httpRequest);

        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );

            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            UserEntity user = principal.getUser();

            // Reset failed attempts on successful login
            user.setFailedLoginAttempts(0);
            user.setLastLoginAt(Instant.now());
            userRepository.save(user);

            String accessToken = tokenProvider.generateAccessToken(user.getId(), user.getUsername());
            String rawRefreshToken = tokenProvider.generateRefreshToken(user.getId());

            // Store hashed refresh token
            RefreshToken storedToken = new RefreshToken();
            storedToken.setUser(user);
            storedToken.setTokenHash(hashToken(rawRefreshToken));
            storedToken.setDeviceInfo(request.getDeviceInfo());
            storedToken.setIpAddress(ipAddress);
            storedToken.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
            refreshTokenRepository.save(storedToken);

            auditService.log(user.getId(), "LOGIN", "USER", user.getId(),
                null, null, ipAddress, "Successful login");

            // Get employee profile if exists
            AuthResponse.EmployeeInfo employeeInfo = null;
            Optional<Employee> empOpt = employeeRepository.findByUserId(user.getId());
            if (empOpt.isPresent()) {
                Employee emp = empOpt.get();
                employeeInfo = AuthResponse.EmployeeInfo.builder()
                    .id(emp.getId())
                    .employeeCode(emp.getEmployeeCode())
                    .fullName(emp.getFullName())
                    .email(emp.getEmail())
                    .build();
            }

            return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .expiresIn(900)
                .userId(user.getId())
                .username(user.getUsername())
                .permissions(principal.getPermissions())
                .employee(employeeInfo)
                .build();

        } catch (LockedException ex) {
            auditService.log(null, "LOGIN_FAILED_LOCKED", "USER", null,
                null, null, ipAddress, "Login attempt on locked account: " + request.getUsername());
            throw new BusinessException("Account is temporarily locked. Please try again later.", 403);
        } catch (AuthenticationException ex) {
            // Increment failed login attempts
            userRepository.findByUsername(request.getUsername()).ifPresent(user -> {
                user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
                if (user.getFailedLoginAttempts() >= 5) {
                    user.setLockedUntil(Instant.now().plus(30, ChronoUnit.MINUTES));
                    log.warn("Account locked due to {} failed attempts: {}", user.getFailedLoginAttempts(), user.getUsername());
                }
                userRepository.save(user);
            });
            auditService.log(null, "LOGIN_FAILED", "USER", null,
                null, null, ipAddress, "Failed login for: " + request.getUsername());
            throw new BusinessException("Invalid username or password.", 401);
        }
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken, HttpServletRequest httpRequest) {
        if (!tokenProvider.isTokenValid(rawRefreshToken)) {
            throw new BusinessException("Invalid or expired refresh token.", 401);
        }

        UUID userId = tokenProvider.getUserIdFromToken(rawRefreshToken);
        String tokenHash = hashToken(rawRefreshToken);

        RefreshToken storedToken = refreshTokenRepository.findByTokenHashAndRevokedFalse(tokenHash)
            .orElseThrow(() -> new BusinessException("Refresh token not found or revoked.", 401));

        if (storedToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException("Refresh token expired.", 401);
        }

        UserEntity user = storedToken.getUser();

        // Rotate refresh token
        storedToken.setRevoked(true);
        storedToken.setRevokedAt(Instant.now());
        refreshTokenRepository.save(storedToken);

        String newAccessToken = tokenProvider.generateAccessToken(user.getId(), user.getUsername());
        String newRawRefreshToken = tokenProvider.generateRefreshToken(user.getId());

        RefreshToken newStoredToken = new RefreshToken();
        newStoredToken.setUser(user);
        newStoredToken.setTokenHash(hashToken(newRawRefreshToken));
        newStoredToken.setDeviceInfo(storedToken.getDeviceInfo());
        newStoredToken.setIpAddress(getClientIp(httpRequest));
        newStoredToken.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        refreshTokenRepository.save(newStoredToken);

        Set<String> permissions = userPermissionRepository.findPermissionNamesByUserId(user.getId());

        return AuthResponse.builder()
            .accessToken(newAccessToken)
            .refreshToken(newRawRefreshToken)
            .expiresIn(900)
            .userId(user.getId())
            .username(user.getUsername())
            .permissions(permissions)
            .build();
    }

    @Transactional
    public void revoke(String rawRefreshToken) {
        String tokenHash = hashToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHashAndRevokedFalse(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            token.setRevokedAt(Instant.now());
            refreshTokenRepository.save(token);
        });
    }

    @Transactional
    public void revokeAllForUser(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
