package com.klu.exam_service.security;

import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

public record AuthenticatedUser(long userId, String role) {

    public static AuthenticatedUser from(OAuth2AuthenticatedPrincipal principal) {
        Object id = principal.getAttribute("userId");
        Object role = principal.getAttribute("role");
        if (!(id instanceof Number number)
                || number.longValue() <= 0
                || !(role instanceof String roleName)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Validated token is missing required identity claims");
        }
        return new AuthenticatedUser(number.longValue(), roleName);
    }
}
