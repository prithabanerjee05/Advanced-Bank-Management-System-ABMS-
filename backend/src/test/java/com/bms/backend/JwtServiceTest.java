package com.bms.backend;

import com.bms.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        // 32-character key for testing
        jwtService = new JwtService("aVerySecureSecretKeyForTestingJwtTokenGeneration123!", 1);
    }

    @Test
    void testGenerateAndValidateToken() {
        String token = jwtService.generateToken("john_doe", 42, "CUSTOMER");
        assertNotNull(token);
        assertTrue(jwtService.validateToken(token));
        assertEquals("john_doe", jwtService.extractUsername(token));
        assertEquals(42, jwtService.extractUserId(token));
        assertEquals("CUSTOMER", jwtService.extractRole(token));
    }

    @Test
    void testInvalidToken() {
        assertFalse(jwtService.validateToken("invalid.token.structure"));
    }
}
