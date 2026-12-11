package com.company.attendance.permissions;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
public interface UserPermissionRepository extends JpaRepository<UserPermission, UUID> {

    List<UserPermission> findByUserId(UUID userId);

    @Query("SELECT up.permission.name FROM UserPermission up WHERE up.user.id = :userId")
    Set<String> findPermissionNamesByUserId(@Param("userId") UUID userId);

    boolean existsByUserIdAndPermissionName(UUID userId, String permissionName);

    @Modifying
    @Query("DELETE FROM UserPermission up WHERE up.user.id = :userId")
    void deleteByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM UserPermission up WHERE up.user.id = :userId AND up.permission.name IN :permissionNames")
    void deleteByUserIdAndPermissionNames(@Param("userId") UUID userId, @Param("permissionNames") List<String> permissionNames);
}
