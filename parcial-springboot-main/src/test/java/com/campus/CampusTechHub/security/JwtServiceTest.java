package com.campus.CampusTechHub.security;

import com.campus.CampusTechHub.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");
    private static final Duration TTL = Duration.ofMinutes(15);
    private static final String ISSUER = "https://campustech-hub.example";
    private static final String AUDIENCE = "campustech-api";
    private final String key = randomKey();

    @Test
    void signsAndReadsAValidTokenForEachRole() {
        var service = service(key, ISSUER, AUDIENCE, NOW);
        for (Role role : Role.values()) {
            var jwt = service.validateToken(service.generateToken(42L, role));
            assertEquals("42", jwt.getSubject());
            assertEquals(role.name(), jwt.getClaimAsString("role"));
            assertEquals(NOW, jwt.getIssuedAt());
            assertEquals(NOW.plus(TTL), jwt.getExpiresAt());
        }
    }

    @Test
    void rejectsWrongSigningKey() {
        var token = service(key, ISSUER, AUDIENCE, NOW).generateToken(42L, Role.USER);
        assertThrows(JwtException.class, () -> service(randomKey(), ISSUER, AUDIENCE, NOW).validateToken(token));
    }

    @Test
    void rejectsExpiredTokensAndTokensIssuedInTheFuture() {
        var token = service(key, ISSUER, AUDIENCE, NOW).generateToken(42L, Role.ADMIN);
        assertThrows(JwtException.class, () -> service(key, ISSUER, AUDIENCE, NOW.plus(TTL)).validateToken(token));
        assertThrows(JwtException.class, () -> service(key, ISSUER, AUDIENCE, NOW.minusSeconds(1)).validateToken(token));
    }

    @Test
    void rejectsAValidlySignedTokenForAnotherApplication() {
        var token = service(key, ISSUER, AUDIENCE, NOW).generateToken(42L, Role.USER);
        assertThrows(JwtException.class, () -> service(key, "https://other.example", AUDIENCE, NOW).validateToken(token));
        assertThrows(JwtException.class, () -> service(key, ISSUER, "other-api", NOW).validateToken(token));
    }

    @Test
    void rejectsInvalidConfigurationAndMalformedInput() {
        assertThrows(IllegalArgumentException.class, () -> service("AA==", ISSUER, AUDIENCE, NOW));
        assertThrows(IllegalArgumentException.class,
                () -> service(key, ISSUER, AUDIENCE, NOW).generateToken(0L, Role.USER));
        assertThrows(JwtException.class, () -> service(key, ISSUER, AUDIENCE, NOW).validateToken("not-a-jwt"));
    }

    private static JwtService service(String key, String issuer, String audience, Instant now) {
        return new JwtService(key, issuer, audience, TTL, Clock.fixed(now, ZoneOffset.UTC));
    }

    private static String randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
