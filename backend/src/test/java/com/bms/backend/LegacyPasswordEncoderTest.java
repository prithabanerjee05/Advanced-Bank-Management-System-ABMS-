package com.bms.backend;

import com.bms.backend.security.LegacySaltedSha256PasswordEncoder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyPasswordEncoderTest {

    private final LegacySaltedSha256PasswordEncoder encoder = new LegacySaltedSha256PasswordEncoder();

    @Test
    void testEncodeAndMatches() {
        String rawPassword = "securePassword123";
        String encoded = encoder.encode(rawPassword);

        assertTrue(encoder.matches(rawPassword, encoded));
        assertFalse(encoder.matches("wrongPassword", encoded));
    }

    @Test
    void testLegacySaltHashVerification() {
        // Known admin credentials from database/schema.sql
        // password: "admin123"
        // salt: "adminsalt01"
        // expected hash: "bc931c0be5457680328c1b801077e8afd22c1be36e58578565f82982ba1efc90"
        String rawPassword = "admin123";
        String salt = "adminsalt01";
        String expectedHash = "bc931c0be5457680328c1b801077e8afd22c1be36e58578565f82982ba1efc90";

        assertTrue(encoder.verifyHash(rawPassword, salt, expectedHash));
        assertFalse(encoder.verifyHash("wrongpass", salt, expectedHash));
    }
}
