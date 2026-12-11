package com.dj.ems.security;

import com.dj.ems.dto.LoginResponse;
import com.dj.ems.entity.Role;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private static final String ISSUER = "ems";
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);

    private final SecretKey signingKey;
    private final JwtParser parser;
    private final Clock clock;

    JwtService(@Value("${ems.auth.jwt-secret}") String encodedSecret, Clock clock) {
        this.clock = clock;
        this.signingKey = readKey(encodedSecret);
        this.parser = Jwts.parser()
                .verifyWith(signingKey)
                .sig().clear().add(Jwts.SIG.HS256).and()
                .requireIssuer(ISSUER)
                .clock(() -> Date.from(clock.instant()))
                .build();
    }

    public LoginResponse issue(String username, Role role, long tokenVersion) {
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = now.plus(TOKEN_LIFETIME);
        String token = Jwts.builder()
                .issuer(ISSUER)
                .subject(username)
                .claim("role", role.name())
                .claim("version", tokenVersion)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
        return new LoginResponse(token, username, role, expiresAt);
    }

    AuthenticatedUser read(String token) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        String username = claims.getSubject();
        String role = claims.get("role", String.class);
        if (username == null || username.isBlank() || role == null || claims.getExpiration() == null
                || !claims.getExpiration().toInstant().isAfter(clock.instant())) {
            throw new JwtException("Invalid token claims");
        }
        Long version = claims.get("version", Long.class);
        return new AuthenticatedUser(username, Role.valueOf(role), version == null ? 0 : version);
    }

    private static SecretKey readKey(String encodedSecret) {
        try {
            byte[] key = Base64.getDecoder().decode(encodedSecret);
            if (key.length >= 32) {
                return new SecretKeySpec(key, "HmacSHA256");
            }
        } catch (IllegalArgumentException ignored) {
            // Use the same configuration error for invalid encoding and a short key.
        }
        throw new IllegalStateException("Set JWT_SECRET to at least 32 random bytes encoded as Base64.");
    }
}
