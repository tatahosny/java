package com.company.attendance.security;

import com.company.attendance.employees.UserEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class UserPrincipal implements UserDetails {

    private final UserEntity user;
    private final Set<String> permissions;

    public UserPrincipal(UserEntity user) {
        this.user = user;
        this.permissions = user.getUserPermissions() != null
                ? user.getUserPermissions().stream()
                    .map(up -> up.getPermission().getName())
                    .collect(Collectors.toSet())
                : Set.of();
    }

    public UUID getUserId() { return user.getId(); }
    public UUID getId() { return user.getId(); }
    public UserEntity getUser() { return user; }
    public Set<String> getPermissions() { return permissions; }
    public boolean hasPermission(String permission) { return permissions.contains(permission); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return permissions.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());
    }

    @Override public String getPassword() { return user.getPasswordHash(); }
    @Override public String getUsername() { return user.getUsername(); }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() {
        return user.getLockedUntil() == null ||
               user.getLockedUntil().isBefore(java.time.Instant.now());
    }
    @Override public boolean isEnabled() { return user.isActive(); }
}
