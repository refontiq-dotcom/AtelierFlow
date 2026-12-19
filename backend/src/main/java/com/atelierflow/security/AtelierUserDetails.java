package com.atelierflow.security;

import com.atelierflow.domain.RoleCode;
import com.atelierflow.domain.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class AtelierUserDetails implements UserDetails {

    private final UUID userId;
    private final UUID workshopId;
    private final String phone;
    private final String passwordHash;
    private final RoleCode role;
    private final boolean active;

    public AtelierUserDetails(User user) {
        this.userId = user.getId();
        this.workshopId = user.getWorkshop().getId();
        this.phone = user.getPhone();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.active = user.isActive() && user.getDeletedAt() == null && user.getWorkshop().isActive();
    }

    public UUID getUserId() { return userId; }
    public UUID getWorkshopId() { return workshopId; }
    public RoleCode getRole() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return phone; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return active; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return active; }
}
