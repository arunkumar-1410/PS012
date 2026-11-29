package com.klu.auth_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;

import com.klu.auth_service.entity.User;
import com.klu.auth_service.service.JwtService;

@SpringBootTest
class AuthServiceApplicationTests {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    void contextLoads() {
    }

    @Test
    void generatedTokenCarriesIdentityRoleIssuerAndAudience() {
        User user = new User();
        user.setId(42L);
        user.setEmail("teacher@example.invalid");
        user.setRole("TEACHER");

        Jwt decoded = jwtDecoder.decode(jwtService.generateToken(user));

        assertEquals(42L, ((Number) decoded.getClaim("userId")).longValue());
        assertEquals("TEACHER", decoded.getClaimAsString("role"));
        assertEquals("teacher@example.invalid", decoded.getSubject());
        assertEquals("https://distributed-online-exam/auth", decoded.getIssuer().toString());
        assertEquals(List.of("distributed-online-exam"), decoded.getAudience());
    }

    @Test
    void acceptsUnexpiredLegacyTokenWithoutIssuerOrAudience() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("student@example.invalid")
                .claim("userId", 7L)
                .claim("role", "STUDENT")
                .issuedAt(now.minusSeconds(30))
                .expiresAt(now.plusSeconds(60))
                .build();

        Jwt decoded = jwtDecoder.decode(encode(claims));

        assertEquals("STUDENT", decoded.getClaimAsString("role"));
        assertEquals("student@example.invalid", decoded.getSubject());
    }

    @Test
    void rejectsExpiredLegacyToken() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("student@example.invalid")
                .claim("userId", 7L)
                .claim("role", "STUDENT")
                .issuedAt(now.minusSeconds(120))
                .expiresAt(now.minusSeconds(60))
                .build();

        assertThrows(JwtException.class, () -> jwtDecoder.decode(encode(claims)));
    }

    private String encode(JwtClaimsSet claims) {
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                claims)).getTokenValue();
    }
}
