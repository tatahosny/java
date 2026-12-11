package com.company.attendance.sessions;

import com.company.attendance.common.BusinessException;
import com.company.attendance.config.AppConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class QrService {

    private final AppConfig appConfig;
    private final QrTokenRepository qrTokenRepository;
    private final QrUsedNonceRepository usedNonceRepository;
    private final SessionRepository sessionRepository;

    public QrTokenRepository getQrTokenRepository() { return qrTokenRepository; }

    private SecretKey getSigningKey() {
        // Derive a key from the QR signing secret using HMAC-SHA256
        byte[] keyBytes = Arrays.copyOf(
            appConfig.getQrSigningSecret().getBytes(StandardCharsets.UTF_8), 32);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Generate a new QR token for the given active session.
     * Invalidates any previous tokens for this session.
     */
    @Transactional
    public QrTokenDto generateQrToken(UUID sessionId) {
        return generateQrToken(sessionId, "CHECK_IN");
    }

    @Transactional
    public QrTokenDto generateQrToken(UUID sessionId, String mode) {
        String effectiveMode = ("CHECK_OUT".equalsIgnoreCase(mode)) ? "CHECK_OUT" : "CHECK_IN";
        AttendanceSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new BusinessException("Session not found", 404));

        if (session.getStatus() != AttendanceSession.SessionStatus.ACTIVE) {
            throw new BusinessException("Session is not active", 400);
        }

        // Invalidate previous tokens for this session
        qrTokenRepository.invalidateBySessionId(sessionId);

        String nonce = UUID.randomUUID().toString().replace("-", "");
        Instant now = Instant.now();
        int expirationSeconds = appConfig.getQrRotationInterval() + 30; // a little buffer
        Instant expiresAt = now.plus(expirationSeconds, ChronoUnit.SECONDS);

        // Build signed JWT as QR payload
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sessionId", sessionId.toString());
        claims.put("nonce", nonce);
        claims.put("mode", effectiveMode);
        claims.put("iat", now.getEpochSecond());
        claims.put("exp", expiresAt.getEpochSecond());

        String signedPayload = Jwts.builder()
            .claims(claims)
            .signWith(getSigningKey())
            .compact();

        // Store in DB
        QrToken qrToken = new QrToken();
        qrToken.setSession(session);
        qrToken.setNonce(nonce);
        qrToken.setTokenPayload(signedPayload);
        qrToken.setExpiresAt(expiresAt);
        qrTokenRepository.save(qrToken);

        return QrTokenDto.builder()
            .token(signedPayload)
            .nonce(nonce)
            .sessionId(sessionId)
            .mode(effectiveMode)
            .expiresAt(expiresAt)
            .rotationIntervalSeconds(appConfig.getQrRotationInterval())
            .build();
    }

    /**
     * Validate a scanned QR token.
     * Returns the session ID on success, throws BusinessException on failure.
     */
    @Transactional
    public QrValidationResult validateQrToken(String token, UUID employeeId) {
        // Parse and verify signature
        Claims claims;
        try {
            claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        } catch (ExpiredJwtException e) {
            throw new BusinessException("QR code has expired. Please scan the current QR code.", 400);
        } catch (JwtException e) {
            log.warn("Invalid QR token submitted by employee {}: {}", employeeId, e.getMessage());
            throw new BusinessException("Invalid QR code. Please scan the displayed QR code.", 400);
        }

        UUID sessionId = UUID.fromString((String) claims.get("sessionId"));
        String nonce = (String) claims.get("nonce");

        // Check expiration
        Instant expiresAt = Instant.ofEpochSecond(((Number) claims.get("exp")).longValue());
        if (Instant.now().isAfter(expiresAt)) {
            throw new BusinessException("QR code has expired. Please scan the current QR code.", 400);
        }

        // Check session is still active
        AttendanceSession session = sessionRepository.findById(sessionId)
            .orElseThrow(() -> new BusinessException("No active attendance session found.", 400));

        if (session.getStatus() != AttendanceSession.SessionStatus.ACTIVE) {
            throw new BusinessException("No active attendance session. The session may have been closed.", 400);
        }

        // Check if token is invalidated
        QrToken dbToken = qrTokenRepository.findByNonce(nonce)
            .orElseThrow(() -> new BusinessException("QR code not recognized. Please scan the current displayed code.", 400));

        if (dbToken.isInvalidated()) {
            throw new BusinessException("QR code has been rotated. Please scan the current QR code.", 400);
        }

        if (Instant.now().isAfter(dbToken.getExpiresAt())) {
            throw new BusinessException("QR code has expired. Please scan the current QR code.", 400);
        }

        return QrValidationResult.builder()
            .session(session)
            .nonce(nonce)
            .build();
    }

    /**
     * Mark a nonce as used for replay protection.
     * Must be called inside the same transaction as attendance recording.
     */
    public void markNonceUsed(String nonce, AttendanceSession session,
                               com.company.attendance.employees.Employee employee) {
        QrUsedNonce used = new QrUsedNonce();
        used.setNonce(nonce);
        used.setSession(session);
        used.setEmployee(employee);
        usedNonceRepository.save(used);
    }

    public boolean isNonceUsedByEmployee(String nonce, UUID employeeId) {
        return usedNonceRepository.existsByNonceAndEmployeeId(nonce, employeeId);
    }

    @lombok.Builder
    @lombok.Data
    public static class QrTokenDto {
        private String token;
        private String nonce;
        private UUID sessionId;
        private String mode;
        private Instant expiresAt;
        private int rotationIntervalSeconds;
    }

    @lombok.Builder
    @lombok.Data
    public static class QrValidationResult {
        private AttendanceSession session;
        private String nonce;
    }
}
