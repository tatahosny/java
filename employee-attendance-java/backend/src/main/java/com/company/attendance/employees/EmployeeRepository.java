package com.company.attendance.employees;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByUserId(UUID userId);
    Optional<Employee> findByEmployeeCode(String employeeCode);
    boolean existsByEmployeeCode(String employeeCode);
    boolean existsByEmail(String email);

    @Query("""
        SELECT e FROM Employee e
        LEFT JOIN FETCH e.department
        LEFT JOIN FETCH e.jobTitle
        LEFT JOIN FETCH e.user
        WHERE e.id = :id
    """)
    Optional<Employee> findByIdWithDetails(@Param("id") UUID id);

    @Query("""
        SELECT e FROM Employee e
        LEFT JOIN FETCH e.department
        LEFT JOIN FETCH e.jobTitle
        WHERE (:search = '' OR LOWER(e.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(e.email) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:departmentId IS NULL OR e.department.id = :departmentId)
        AND (:active IS NULL OR e.active = :active)
    """)
    Page<Employee> searchEmployees(
        @Param("search") String search,
        @Param("departmentId") UUID departmentId,
        @Param("active") Boolean active,
        Pageable pageable);

    @Query("SELECT COUNT(e) FROM Employee e WHERE e.active = TRUE")
    long countActive();
}
