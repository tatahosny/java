package com.company.attendance.permissions;

import com.company.attendance.audit.AuditService;
import com.company.attendance.common.ApiResponse;
import com.company.attendance.employees.UserEntity;
import com.company.attendance.employees.UserRepository;
import com.company.attendance.security.PermissionChecker;
import com.company.attendance.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionRepository permissionRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final PermissionChecker permissionChecker;

    @GetMapping("/permissions")
    public ResponseEntity<ApiResponse<List<Permission>>> getAllPermissions() {
        permissionChecker.requirePermission("permissions.view");
        return ResponseEntity.ok(ApiResponse.ok(permissionRepository.findAllByOrderByCategoryAscNameAsc()));
    }

    @GetMapping("/users/{userId}/permissions")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getUserPermissions(@PathVariable UUID userId) {
        permissionChecker.requirePermission("permissions.view");

        List<UserPermission> granted = userPermissionRepository.findByUserId(userId);
        Set<String> grantedNames = granted.stream()
            .map(up -> up.getPermission().getName())
            .collect(Collectors.toSet());

        List<Permission> allPermissions = permissionRepository.findAllByOrderByCategoryAscNameAsc();

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
            "allPermissions", allPermissions,
            "grantedPermissions", grantedNames
        )));
    }

    @PutMapping("/users/{userId}/permissions")
    public ResponseEntity<ApiResponse<Void>> setUserPermissions(
            @PathVariable UUID userId,
            @RequestBody Map<String, List<String>> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        permissionChecker.requirePermission("permissions.manage");

        List<String> newPermissionNames = body.get("permissions");
        if (newPermissionNames == null) {
            newPermissionNames = Collections.emptyList();
        }

        UserEntity targetUser = userRepository.findById(userId)
            .orElseThrow(() -> new com.company.attendance.common.BusinessException("User not found", 404));

        // Get current permissions for audit
        Set<String> before = userPermissionRepository.findPermissionNamesByUserId(userId);

        // Clear all current permissions
        userPermissionRepository.deleteByUserId(userId);

        // Grant the new set
        for (String permName : newPermissionNames) {
            Permission perm = permissionRepository.findByName(permName)
                .orElse(null);
            if (perm != null) {
                UserPermission up = new UserPermission();
                up.setUser(targetUser);
                up.setPermission(perm);
                up.setGrantedBy(principal.getUserId());
                userPermissionRepository.save(up);
            }
        }

        auditService.log(principal.getUserId(), "PERMISSIONS_CHANGED", "USER", userId,
            Map.of("permissions", before),
            Map.of("permissions", new HashSet<>(newPermissionNames)),
            null, "Permissions updated for user: " + targetUser.getUsername());

        return ResponseEntity.ok(ApiResponse.okMessage("Permissions updated successfully"));
    }
}
