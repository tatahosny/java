package com.company.attendance.sessions;

import com.company.attendance.employees.Employee;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "qr_used_nonces")
@EntityListeners(AuditingEntityListener.class)
public class QrUsedNonce {

    @Id
    @Column(name = "nonce", nullable = false, length = 64)
    private String nonce;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @CreatedDate
    @Column(name = "used_at", updatable = false, nullable = false)
    private Instant usedAt;
}
