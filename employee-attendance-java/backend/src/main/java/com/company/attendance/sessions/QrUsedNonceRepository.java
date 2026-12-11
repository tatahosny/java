package com.company.attendance.sessions;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface QrUsedNonceRepository extends JpaRepository<QrUsedNonce, String> {
    boolean existsByNonceAndEmployeeId(String nonce, UUID employeeId);
    boolean existsByNonce(String nonce);
}
