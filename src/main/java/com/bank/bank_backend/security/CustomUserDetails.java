package com.bank.bank_backend.security;

import com.bank.bank_backend.entity.Role;
import com.bank.bank_backend.entity.User;
import com.bank.bank_backend.entity.UserStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/** What Spring Security knows about the logged-in user. Also available in controllers. */
public class CustomUserDetails implements UserDetails {

    private final Long userId;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final UserStatus status;
    private final LocalDateTime lockedUntil;

    public CustomUserDetails(User user) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.status = user.getStatus();
        this.lockedUntil = user.getLockedUntil();
    }

    public Long getUserId() { return userId; }
    public Role getRole()   { return role; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired()     { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }

    /** Locked after 5 failed logins until locked_until passes (set by sp_record_login_failure). */
    @Override public boolean isAccountNonLocked() {
        return lockedUntil == null || lockedUntil.isBefore(LocalDateTime.now());
    }

    /** Only ACTIVE users can log in: PENDING (KYC not done) and BLOCKED are refused. */
    @Override public boolean isEnabled() { return status == UserStatus.ACTIVE; }
}