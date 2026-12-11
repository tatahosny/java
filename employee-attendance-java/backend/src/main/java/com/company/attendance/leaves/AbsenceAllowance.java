package com.company.attendance.leaves;

import com.company.attendance.employees.Employee;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "absence_allowances",
    uniqueConstraints = @UniqueConstraint(name = "uq_allowance_emp_year_month", columnNames = {"employee_id", "year", "month"}))
@EntityListeners(AuditingEntityListener.class)
public class AbsenceAllowance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false)
    private int month;

    @Column(name = "allowed_days", nullable = false)
    private int allowedDays = 2;

    @Column(name = "used_days", nullable = false)
    private int usedDays = 0;

    @Column(name = "remaining_days", nullable = false)
    private int remainingDays = 2;

    @Column(name = "reset_at", nullable = false)
    private Instant resetAt = Instant.now();

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
}
