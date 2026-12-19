package com.legaldms.dmsbackend.web;

import com.legaldms.dmsbackend.security.UserPrincipal;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;

/**
 * Resolves the authenticated principal for controllers.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UserPrincipal require(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        throw new InsufficientAuthenticationException("Not authenticated");
    }
}
