package com.company.attendance.sessions;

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
@Table(name = "qr_tokens")
@EntityListeners(AuditingEntityListener.class)
public class QrToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    @Column(name = "nonce", nullable = false, unique = true, length = 64)
    private String nonce;

    @Column(name = "token_payload", nullable = false, columnDefinition = "TEXT")
    private String tokenPayload;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "is_invalidated", nullable = false)
    private boolean invalidated = false;

    @CreatedDate
    @Column(name = "issued_at", updatable = false, nullable = false)
    private Instant issuedAt;
}
