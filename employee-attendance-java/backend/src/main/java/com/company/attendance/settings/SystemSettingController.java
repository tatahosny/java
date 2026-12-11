package com.company.attendance.settings;

import com.company.attendance.audit.AuditService;
import com.company.attendance.common.ApiResponse;
import com.company.attendance.common.BusinessException;
import com.company.attendance.employees.UserEntity;
import com.company.attendance.employees.UserRepository;
import com.company.attendance.security.PermissionChecker;
import com.company.attendance.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SystemSettingController {

    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final PermissionChecker permissionChecker;

    @Data
    public static class UpdateSettingDto {
        @NotBlank
        private String value;
    }

    @GetMapping
    public ApiResponse<List<SystemSetting>> getAllSettings() {
        permissionChecker.requirePermission("settings.view");
        List<SystemSetting> settings = settingRepository.findAll();
        // Mask sensitive settings
        settings.forEach(s -> {
            if (s.isSensitive()) {
                s.setSettingValue("********");
            }
        });
        return ApiResponse.ok(settings);
    }

    @PutMapping("/{key}")
    public ApiResponse<SystemSetting> updateSetting(
            @PathVariable String key,
            @Valid @RequestBody UpdateSettingDto dto,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        permissionChecker.requirePermission("settings.view");

        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElseThrow(() -> new BusinessException("Setting not found: " + key, "NOT_FOUND", 404));

        UserEntity user = userRepository.findById(currentUser.getId()).orElse(null);

        String oldValue = setting.isSensitive() ? "[MASKED]" : setting.getSettingValue();
        setting.setSettingValue(dto.getValue());
        setting.setUpdatedBy(user);
        setting.setUpdatedAt(Instant.now());

        SystemSetting saved = settingRepository.save(setting);

        auditService.log(
                currentUser.getId(),
                "SETTING_UPDATED",
                "SystemSetting",
                saved.getId(),
                oldValue,
                "Updated setting " + key
        );

        if (saved.isSensitive()) {
            saved.setSettingValue("********");
        }
        return ApiResponse.ok("Setting updated", saved);
    }
}
