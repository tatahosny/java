package com.company.attendance.desktop.api;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Manages the client-side session, JWT tokens, and user permissions.
 */
public class AuthManager {

    private static AuthManager instance;

    private String accessToken;
    private String refreshToken;
    private UUID userId;
    private String username;
    private String fullName;
    private Set<String> permissions = new HashSet<>();

    private AuthManager() {}

    public static synchronized AuthManager getInstance() {
        if (instance == null) {
            instance = new AuthManager();
        }
        return instance;
    }

    public void setSession(String accessToken, String refreshToken, UUID userId, String username, String fullName, Set<String> permissions) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.permissions = permissions != null ? new HashSet<>(permissions) : new HashSet<>();
    }

    public synchronized void updateTokens(String accessToken, String refreshToken) {
        this.accessToken = accessToken;
        if (refreshToken != null && !refreshToken.isBlank()) {
            this.refreshToken = refreshToken;
        }
    }

    public void clear() {
        this.accessToken = null;
        this.refreshToken = null;
        this.userId = null;
        this.username = null;
        this.fullName = null;
        this.permissions.clear();
    }

    public boolean isAuthenticated() {
        return accessToken != null && !accessToken.isBlank();
    }

    public boolean hasPermission(String permission) {
        if (permissions.contains("SUPER_ADMIN")) {
            return true;
        }
        return permissions.contains(permission);
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName != null ? fullName : username;
    }

    public Set<String> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }
}
