package com.bms.backend;

import com.bms.backend.dto.AuthResponse;
import com.bms.backend.dto.LoginRequest;
import com.bms.backend.dto.RegisterRequest;
import com.bms.backend.entity.Account;
import com.bms.backend.entity.User;
import com.bms.backend.exception.BankingException;
import com.bms.backend.model.UserRole;
import com.bms.backend.model.UserStatus;
import com.bms.backend.repository.AccountRepository;
import com.bms.backend.repository.UserRepository;
import com.bms.backend.security.JwtService;
import com.bms.backend.security.LegacySaltedSha256PasswordEncoder;
import com.bms.backend.service.AuditService;
import com.bms.backend.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceSecurityTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AuditService auditService;

    private PasswordEncoder bcryptEncoder;
    private LegacySaltedSha256PasswordEncoder legacyEncoder;
    private JwtService jwtService;
    private AuthService authService;

    private static final String TEST_SECRET = "aVerySecureSecretKeyForTestingJwtTokenGeneration123!";

    @BeforeEach
    void setUp() {
        bcryptEncoder = new BCryptPasswordEncoder(12);
        legacyEncoder = new LegacySaltedSha256PasswordEncoder();
        jwtService = new JwtService(TEST_SECRET, 24);

        authService = new AuthService(
                userRepository,
                accountRepository,
                bcryptEncoder,
                legacyEncoder,
                jwtService,
                auditService
        );
    }

    @Test
    void testNewRegistrationUsesBCrypt() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setPassword("Password123!");
        req.setFullName("New User");
        req.setEmail("newuser@example.com");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);
        when(accountRepository.findByAccountNumber(anyString())).thenReturn(Optional.empty());

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setUserId(101);
            return u;
        });

        AuthResponse res = authService.register(req, "127.0.0.1");
        assertNotNull(res.getToken());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        // Must start with standard BCrypt identifier and have empty string salt
        assertTrue(savedUser.getPasswordHash().startsWith("$2a$") || savedUser.getPasswordHash().startsWith("$2b$"));
        assertTrue(bcryptEncoder.matches("Password123!", savedUser.getPasswordHash()));
        assertEquals("", savedUser.getPasswordSalt());
    }

    @Test
    void testLegacyLoginSucceedsAndTransparentlyUpgradesToBCrypt() {
        String rawPassword = "legacyPassword123";
        String salt = legacyEncoder.generateSalt();
        String sha256Hash = legacyEncoder.hashPassword(rawPassword, salt);

        User legacyUser = new User("legacy_customer", sha256Hash, salt, UserRole.CUSTOMER, "Legacy Customer", "legacy@example.com");
        legacyUser.setUserId(202);
        legacyUser.setStatus(UserStatus.ACTIVE);

        when(userRepository.findByUsername("legacy_customer")).thenReturn(Optional.of(legacyUser));

        LoginRequest req = new LoginRequest();
        req.setUsername("legacy_customer");
        req.setPassword(rawPassword);

        AuthResponse res = authService.login(req, "127.0.0.1");

        assertNotNull(res);
        assertNotNull(res.getToken());

        // Verify transparent upgrade in repository
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User upgradedUser = captor.getValue();

        assertTrue(upgradedUser.getPasswordHash().startsWith("$2a$") || upgradedUser.getPasswordHash().startsWith("$2b$"));
        assertTrue(bcryptEncoder.matches(rawPassword, upgradedUser.getPasswordHash()));
        assertEquals("", upgradedUser.getPasswordSalt());
    }

    @Test
    void testFailedLegacyLoginDoesNotUpgradeHash() {
        String rawPassword = "correctPassword";
        String salt = legacyEncoder.generateSalt();
        String sha256Hash = legacyEncoder.hashPassword(rawPassword, salt);

        User legacyUser = new User("legacy_customer", sha256Hash, salt, UserRole.CUSTOMER, "Legacy Customer", "legacy@example.com");
        legacyUser.setUserId(202);
        legacyUser.setStatus(UserStatus.ACTIVE);

        when(userRepository.findByUsername("legacy_customer")).thenReturn(Optional.of(legacyUser));

        LoginRequest req = new LoginRequest();
        req.setUsername("legacy_customer");
        req.setPassword("wrongPasswordGuessed");

        assertThrows(BankingException.class, () -> authService.login(req, "127.0.0.1"));

        // Verify save was NEVER called
        verify(userRepository, never()).save(any(User.class));
        assertEquals(sha256Hash, legacyUser.getPasswordHash());
        assertEquals(salt, legacyUser.getPasswordSalt());
    }

    @Test
    void testBCryptLoginSucceedsWithoutRehashing() {
        String rawPassword = "bcryptPassword999!";
        String bcryptHash = bcryptEncoder.encode(rawPassword);

        User bcryptUser = new User("bcrypt_customer", bcryptHash, "", UserRole.CUSTOMER, "Bcrypt Customer", "bcrypt@example.com");
        bcryptUser.setUserId(303);
        bcryptUser.setStatus(UserStatus.ACTIVE);

        when(userRepository.findByUsername("bcrypt_customer")).thenReturn(Optional.of(bcryptUser));

        LoginRequest req = new LoginRequest();
        req.setUsername("bcrypt_customer");
        req.setPassword(rawPassword);

        AuthResponse res = authService.login(req, "127.0.0.1");
        assertNotNull(res);
        assertNotNull(res.getToken());

        // Save should not be called because it is already BCrypt
        verify(userRepository, never()).save(any(User.class));
    }
}
