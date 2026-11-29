package com.bms.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final String DEV_DEFAULT_SECRET = "bmsDefaultSecretKeyForJwtAuthenticationMin32Chars!";

    private final SecretKey secretKey;
    private final long expirationMillis;

    @Autowired
    public JwtService(
            @Value("${jwt.secret:}") String secret,
            @Value("${jwt.expiration-hours:24}") long expirationHours,
            Environment environment) {
        this(secret, expirationHours, environment != null && environment.acceptsProfiles(Profiles.of("prod")));
    }

    public JwtService(String secret, long expirationHours) {
        this(secret, expirationHours, false);
    }

    private JwtService(String secret, long expirationHours, boolean isProd) {
        if (secret == null || secret.trim().isEmpty()) {
            if (isProd) {
                throw new IllegalStateException("CRITICAL: Production JWT secret must be provided via JWT_SECRET environment variable.");
            }
            log.warn("[SECURITY WARNING] No JWT secret configured. Using development fallback secret. NEVER use this in production!");
            secret = DEV_DEFAULT_SECRET;
        }

        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);

        if (isProd) {
            if (keyBytes.length < 32) {
                throw new IllegalStateException("CRITICAL: Production JWT secret must be at least 32 bytes (256 bits). Found: " + keyBytes.length + " bytes.");
            }
            if (DEV_DEFAULT_SECRET.equals(secret.trim())) {
                throw new IllegalStateException("CRITICAL: Production JWT secret cannot use the development-default key.");
            }
        } else {
            if (keyBytes.length < 32) {
                throw new IllegalArgumentException("JWT secret must be at least 32 bytes (256 bits). Provided key length: " + keyBytes.length + " bytes.");
            }
        }

        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMillis = expirationHours * 60 * 60 * 1000;
    }

    public String generateToken(String username, Integer userId, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("role", role);

        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMillis))
                .signWith(secretKey)
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    public Integer extractUserId(String token) {
        return (Integer) extractClaims(token).get("userId");
    }

    public String extractRole(String token) {
        return (String) extractClaims(token).get("role");
    }

    public boolean validateToken(String token) {
        try {
            Claims claims = extractClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
