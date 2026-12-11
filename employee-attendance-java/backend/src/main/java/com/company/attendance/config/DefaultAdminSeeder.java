package com.company.attendance.config;

import com.company.attendance.employees.UserEntity;
import com.company.attendance.employees.UserRepository;
import com.company.attendance.permissions.Permission;
import com.company.attendance.permissions.PermissionRepository;
import com.company.attendance.permissions.UserPermission;
import com.company.attendance.permissions.UserPermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Seeds the default administrator account and grants all permissions if not already present.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultAdminSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PermissionRepository permissionRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        UserEntity admin = userRepository.findByUsername("admin").orElseGet(() -> {
            UserEntity user = new UserEntity();
            user.setUsername("admin");
            user.setPasswordHash(passwordEncoder.encode("Admin@123456"));
            user.setActive(true);
            UserEntity saved = userRepository.save(user);
            log.info("Seeded default administrator account: admin");
            return saved;
        });

        if (userPermissionRepository.findByUserId(admin.getId()).isEmpty()) {
            List<Permission> allPermissions = permissionRepository.findAll();
            for (Permission permission : allPermissions) {
                UserPermission up = new UserPermission();
                up.setUser(admin);
                up.setPermission(permission);
                userPermissionRepository.save(up);
            }
            log.info("Granted {} permissions to default admin user", allPermissions.size());
        }
    }
}
