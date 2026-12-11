package com.company.attendance.sessions;

import com.company.attendance.audit.AuditService;
import com.company.attendance.common.BusinessException;
import com.company.attendance.employees.UserEntity;
import com.company.attendance.employees.UserRepository;
import com.company.attendance.schedules.WorkSchedule;
import com.company.attendance.schedules.WorkScheduleRepository;
import com.company.attendance.security.PermissionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final SessionRepository sessionRepository;
    private final WorkScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final QrService qrService;
    private final AuditService auditService;
    private final PermissionChecker permissionChecker;

    @Transactional
    public AttendanceSession createSession(String name, LocalDate sessionDate,
                                           UUID scheduleId, UUID currentUserId,
                                           Integer graceMinutes, Integer absentCutoffMinutes,
                                           Integer workDurationMinutes) {
        permissionChecker.requirePermission("attendance.sessions.manage");

        UserEntity creator = userRepository.findById(currentUserId)
            .orElseThrow(() -> new BusinessException("User not found", 404));

        AttendanceSession session = new AttendanceSession();
        session.setName(name != null ? name : "Session " + sessionDate);
        session.setSessionDate(sessionDate);
        session.setCreatedBy(creator);
        if (graceMinutes != null && graceMinutes >= 0) {
            session.setGraceMinutes(graceMinutes);
        }
        if (absentCutoffMinutes != null && absentCutoffMinutes >= 0) {
            session.setAbsentCutoffMinutes(absentCutoffMinutes);
        }
        if (workDurationMinutes != null && workDurationMinutes > 0) {
            session.setWorkDurationMinutes(workDurationMinutes);
        }

        if (scheduleId != null) {
            WorkSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new BusinessException("Schedule not found", 404));
            session.setSchedule(schedule);
        }

        session = sessionRepository.save(session);
        auditService.log(currentUserId, "SESSION_CREATED", "ATTENDANCE_SESSION",
            session.getId(), null, null, null, "Session created: " + session.getName());

        return session;
    }

    @Transactional
    public AttendanceSession startSession(UUID sessionId, UUID currentUserId) {
        permissionChecker.requirePermission("attendance.sessions.manage");

        AttendanceSession session = getSession(sessionId);
        if (session.getStatus() != AttendanceSession.SessionStatus.CREATED
                && session.getStatus() != AttendanceSession.SessionStatus.PAUSED) {
            throw new BusinessException("Session can only be started from CREATED or PAUSED state", 400);
        }

        session.setStatus(AttendanceSession.SessionStatus.ACTIVE);
        session.setStartedAt(Instant.now());
        session = sessionRepository.save(session);

        auditService.log(currentUserId, "SESSION_STARTED", "ATTENDANCE_SESSION",
            session.getId(), null, null, null, "Session started: " + session.getName());

        return session;
    }

    @Transactional
    public AttendanceSession pauseSession(UUID sessionId, UUID currentUserId) {
        permissionChecker.requirePermission("attendance.sessions.manage");

        AttendanceSession session = getSession(sessionId);
        if (session.getStatus() != AttendanceSession.SessionStatus.ACTIVE) {
            throw new BusinessException("Only active sessions can be paused", 400);
        }

        // Invalidate current QR tokens
        qrService.getQrTokenRepository().invalidateBySessionId(sessionId);

        session.setStatus(AttendanceSession.SessionStatus.PAUSED);
        session.setPausedAt(Instant.now());
        session = sessionRepository.save(session);

        auditService.log(currentUserId, "SESSION_PAUSED", "ATTENDANCE_SESSION",
            session.getId(), null, null, null, "Session paused: " + session.getName());

        return session;
    }

    @Transactional
    public AttendanceSession closeSession(UUID sessionId, UUID currentUserId) {
        permissionChecker.requirePermission("attendance.sessions.manage");

        AttendanceSession session = getSession(sessionId);
        if (session.getStatus() == AttendanceSession.SessionStatus.CLOSED) {
            throw new BusinessException("Session is already closed", 400);
        }

        // Invalidate all QR tokens
        qrService.getQrTokenRepository().invalidateBySessionId(sessionId);

        session.setStatus(AttendanceSession.SessionStatus.CLOSED);
        session.setClosedAt(Instant.now());
        session = sessionRepository.save(session);

        auditService.log(currentUserId, "SESSION_CLOSED", "ATTENDANCE_SESSION",
            session.getId(), null, null, null, "Session closed: " + session.getName());

        return session;
    }

    @Transactional
    public QrService.QrTokenDto generateQrCode(UUID sessionId, UUID currentUserId, String mode) {
        permissionChecker.requirePermission("attendance.sessions.manage");
        return qrService.generateQrToken(sessionId, mode);
    }

    @Transactional(readOnly = true)
    public Page<AttendanceSession> getSessions(LocalDate date, Pageable pageable) {
        permissionChecker.requirePermission("attendance.sessions.manage");
        LocalDate target = date != null ? date : LocalDate.now();
        return sessionRepository.findBySessionDateBetweenOrderByCreatedAtDesc(target, target, pageable);
    }

    @Transactional(readOnly = true)
    public List<AttendanceSession> getActiveSessions() {
        return sessionRepository.findActiveSessions();
    }

    @Transactional(readOnly = true)
    public AttendanceSession getSession(UUID sessionId) {
        return sessionRepository.findById(sessionId)
            .orElseThrow(() -> new BusinessException("Session not found", 404));
    }
}
