package com.klu.evaluation_service.security;

import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;

public record AuthenticatedUser(long userId, String role) {

    public static AuthenticatedUser from(OAuth2AuthenticatedPrincipal principal) {
        Object id = principal.getAttribute("userId");
        Object role = principal.getAttribute("role");
        if (!(id instanceof Number number) || !(role instanceof String roleName)) {
            throw new IllegalStateException("Validated token is missing required identity claims");
        }
        return new AuthenticatedUser(number.longValue(), roleName);
    }
}
