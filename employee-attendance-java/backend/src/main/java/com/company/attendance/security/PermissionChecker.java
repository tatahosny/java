package com.company.attendance.security;

import com.company.attendance.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Utility class to check permissions on the currently authenticated user.
 * All API-level permission enforcement must go through this class.
 */
@Component("permissionChecker")
public class PermissionChecker {

    public UserPrincipal getCurrentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof UserPrincipal)) {
            throw new BusinessException("Not authenticated", 401);
        }
        return (UserPrincipal) auth.getPrincipal();
    }

    public UUID getCurrentUserId() {
        return getCurrentPrincipal().getUserId();
    }

    public boolean hasPermission(String permission) {
        return getCurrentPrincipal().hasPermission(permission);
    }

    /**
     * Throws 403 if the current user does not have the given permission.
     * Use this for imperative permission checks inside service methods.
     */
    public void requirePermission(String permission) {
        if (!hasPermission(permission)) {
            throw new BusinessException(
                "Access denied: permission '" + permission + "' is required.", 403);
        }
    }

    /**
     * Used in @PreAuthorize annotations.
     * Example: @PreAuthorize("@permissionChecker.check('employees.view')")
     */
    public boolean check(String permission) {
        try {
            return hasPermission(permission);
        } catch (BusinessException e) {
            return false;
        }
    }
}
