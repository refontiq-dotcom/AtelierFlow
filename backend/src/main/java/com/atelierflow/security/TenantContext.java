package com.atelierflow.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;

import java.util.UUID;

public final class TenantContext {

    private TenantContext() {}

    public static AtelierUserDetails requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AtelierUserDetails details)) {
            throw new AccessDeniedException("Authentification requise");
        }
        return details;
    }

    public static UUID requireWorkshopId() {
        return requireCurrentUser().getWorkshopId();
    }

    public static UUID requireUserId() {
        return requireCurrentUser().getUserId();
    }
}
