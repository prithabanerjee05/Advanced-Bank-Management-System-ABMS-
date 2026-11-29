package com.bms.backend;

import com.bms.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String VALID_TEST_SECRET = "aVerySecureSecretKeyForTestingJwtTokenGeneration123!";
    private static final String DEV_DEFAULT_SECRET = "bmsDefaultSecretKeyForJwtAuthenticationMin32Chars!";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(VALID_TEST_SECRET, 1);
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
    void testInvalidTokenStructure() {
        assertFalse(jwtService.validateToken("invalid.token.structure"));
    }

    @Test
    void testTamperedTokenFailsValidation() {
        String token = jwtService.generateToken("john_doe", 42, "CUSTOMER");
        String tampered = token.substring(0, token.length() - 5) + "abcde";
        assertFalse(jwtService.validateToken(tampered));
    }

    @Test
    void testExpiredTokenValidation() throws InterruptedException {
        JwtService fastExpiringService = new JwtService(VALID_TEST_SECRET, 0);
        String token = fastExpiringService.generateToken("fast_user", 10, "CUSTOMER");
        Thread.sleep(10);
        assertFalse(fastExpiringService.validateToken(token));
    }

    @Test
    void testShortSecretRejectedInNonProd() {
        MockEnvironment devEnv = new MockEnvironment().withProperty("dummy", "1");
        devEnv.setActiveProfiles("dev");
        assertThrows(IllegalArgumentException.class, () ->
                new JwtService("tooShortKey", 1, devEnv));
    }

    @Test
    void testNonProdMissingSecretUsesDevFallback() {
        MockEnvironment devEnv = new MockEnvironment();
        devEnv.setActiveProfiles("dev");
        JwtService devService = new JwtService("", 1, devEnv);
        String token = devService.generateToken("dev_user", 1, "CUSTOMER");
        assertTrue(devService.validateToken(token));
    }

    @Test
    void testProdProfileRejectsMissingBlankShortAndDefaultSecrets() {
        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod");

        assertThrows(IllegalStateException.class, () -> new JwtService("", 1, prodEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService("   ", 1, prodEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService(null, 1, prodEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService("shortKeyUnder32Bytes", 1, prodEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService(DEV_DEFAULT_SECRET, 1, prodEnv));
    }

    @Test
    void testMultiProfileProdTidbEnforcesProductionRestrictions() {
        MockEnvironment prodTidbEnv = new MockEnvironment();
        prodTidbEnv.setActiveProfiles("prod", "tidb");

        assertThrows(IllegalStateException.class, () -> new JwtService("", 1, prodTidbEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService("   ", 1, prodTidbEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService("shortKeyUnder32Bytes", 1, prodTidbEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService(DEV_DEFAULT_SECRET, 1, prodTidbEnv));

        JwtService validService = new JwtService(VALID_TEST_SECRET, 24, prodTidbEnv);
        String token = validService.generateToken("prod_user", 7, "ADMIN");
        assertTrue(validService.validateToken(token));
        assertEquals("ADMIN", validService.extractRole(token));
    }

    @Test
    void testValidProductionSecretAccepted() {
        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod");

        JwtService prodService = new JwtService(VALID_TEST_SECRET, 24, prodEnv);
        String token = prodService.generateToken("prod_admin", 1, "ADMIN");
        assertTrue(prodService.validateToken(token));
        assertEquals("prod_admin", prodService.extractUsername(token));
    }
}
