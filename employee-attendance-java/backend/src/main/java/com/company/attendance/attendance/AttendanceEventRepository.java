package com.company.attendance.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AttendanceEventRepository extends JpaRepository<AttendanceEvent, UUID> {
    List<AttendanceEvent> findByAttendanceRecordId(UUID recordId);
    List<AttendanceEvent> findBySessionId(UUID sessionId);
    boolean existsByAttendanceRecordIdAndEventType(UUID recordId, AttendanceEvent.EventType eventType);
}
