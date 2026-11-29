package com.klu.submission_service.security;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OAuth2IntrospectionException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class AuthTokenIntrospector implements OpaqueTokenIntrospector {

    private static final Set<String> ALLOWED_ROLES = Set.of("STUDENT", "TEACHER", "ADMIN");
    private static final ParameterizedTypeReference<Map<String, Object>> CLAIMS_TYPE =
            new ParameterizedTypeReference<>() {};

    private final LoadBalancerClient loadBalancerClient;
    private final RestClient authClient = RestClient.create();

    public AuthTokenIntrospector(LoadBalancerClient loadBalancerClient) {
        this.loadBalancerClient = loadBalancerClient;
    }

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        ServiceInstance authInstance = loadBalancerClient.choose("AUTH-SERVICE");
        if (authInstance == null) {
            throw new OAuth2IntrospectionException("Auth Service is unavailable");
        }

        Map<String, Object> claims;
        try {
            claims = authClient.get()
                    .uri(authInstance.getUri().resolve("/api/auth/introspect"))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(CLAIMS_TYPE);
        } catch (HttpClientErrorException.Unauthorized exception) {
            throw new BadOpaqueTokenException("Invalid bearer token");
        }

        if (claims == null || !Boolean.TRUE.equals(claims.get("active"))) {
            throw new BadOpaqueTokenException("Invalid bearer token");
        }
        normalizeTimestampClaim(claims, "iat");
        normalizeTimestampClaim(claims, "exp");

        Object subjectValue = claims.get("sub");
        Object roleValue = claims.get("role");
        Object userIdValue = claims.get("userId");
        if (!(subjectValue instanceof String subject)
                || !(roleValue instanceof String role)
                || !ALLOWED_ROLES.contains(role)
                || !(userIdValue instanceof Number userId)) {
            throw new BadOpaqueTokenException("Invalid bearer token claims");
        }

        claims.put("userId", userId.longValue());
        return new org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal(
                subject,
                claims,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    private static void normalizeTimestampClaim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        if (value instanceof String timestamp) {
            try {
                claims.put(name, Instant.parse(timestamp));
            } catch (DateTimeParseException exception) {
                throw new BadOpaqueTokenException("Invalid bearer token timestamp");
            }
        } else if (value instanceof Number timestamp) {
            claims.put(name, Instant.ofEpochSecond(timestamp.longValue()));
        } else if (value != null && !(value instanceof Instant)) {
            throw new BadOpaqueTokenException("Invalid bearer token timestamp");
        }
    }
}
