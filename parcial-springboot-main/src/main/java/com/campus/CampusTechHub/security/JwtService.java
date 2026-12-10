package com.campus.CampusTechHub.security;

import com.campus.CampusTechHub.entity.Role;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

/** Issues and validates tokens without registering a Spring bean or changing web security. */
public final class JwtService {
    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final String issuer;
    private final String audience;
    private final Duration lifetime;
    private final Clock clock;

    public JwtService(String base64Secret, String issuer, String audience, Duration lifetime, Clock clock) {
        this.issuer = requireText(issuer, "issuer");
        this.audience = requireText(audience, "audience");
        this.lifetime = Objects.requireNonNull(lifetime, "lifetime");
        if (lifetime.compareTo(Duration.ofSeconds(1)) < 0 || lifetime.getNano() != 0) {
            throw new IllegalArgumentException("lifetime must be a positive number of whole seconds");
        }
        this.clock = Objects.requireNonNull(clock, "clock");

        byte[] secret = Base64.getDecoder().decode(requireText(base64Secret, "base64Secret"));
        try {
            if (secret.length < 32) {
                throw new IllegalArgumentException("The signing key must contain at least 32 bytes");
            }
            var key = new SecretKeySpec(secret, "HmacSHA256");
            this.encoder = NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
            this.decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
            this.decoder.setJwtValidator(this::validateClaims);
        } finally {
            Arrays.fill(secret, (byte) 0);
        }
    }

    public String generateToken(Long userId, Role role) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("userId must be a positive persisted ID");
        }
        Objects.requireNonNull(role, "role");
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        var claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(userId.toString())
                .audience(List.of(audience))
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .claim("role", role.name())
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public Jwt validateToken(String compactToken) {
        return decoder.decode(compactToken);
    }

    private OAuth2TokenValidatorResult validateClaims(Jwt token) {
        Instant now = clock.instant();
        Instant issued = token.getIssuedAt();
        Instant expires = token.getExpiresAt();
        Instant notBefore = token.getNotBefore();
        String subject = token.getSubject();
        String role = token.getClaimAsString("role");
        if (!issuer.equals(token.getClaimAsString("iss"))
                || !List.of(audience).equals(token.getAudience())
                || !isPositiveId(subject)
                || !(Role.ADMIN.name().equals(role) || Role.USER.name().equals(role))
                || issued == null || issued.isAfter(now)
                || expires == null || !expires.isAfter(now) || !expires.isAfter(issued)
                || expires.isAfter(issued.plus(lifetime))
                || (notBefore != null && notBefore.isAfter(now))) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static boolean isPositiveId(String subject) {
        try {
            return Long.parseLong(subject) > 0;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
