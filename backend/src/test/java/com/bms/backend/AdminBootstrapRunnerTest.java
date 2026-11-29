package com.bms.backend;

import com.bms.backend.config.AdminBootstrapRunner;
import com.bms.backend.entity.User;
import com.bms.backend.model.UserRole;
import com.bms.backend.model.UserStatus;
import com.bms.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapRunnerTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(12);
    }

    @Test
    void testFirstTimeAdminBootstrapCreatesBCryptAdminWithEmptySalt() {
        String initialPass = "TestBootstrapPass!#2026";
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(userRepository.existsByUsername("admin")).thenReturn(false);

        AdminBootstrapRunner runner = new AdminBootstrapRunner(userRepository, passwordEncoder, initialPass);
        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User savedAdmin = captor.getValue();

        assertEquals("admin", savedAdmin.getUsername());
        assertEquals(UserRole.ADMIN, savedAdmin.getRole());
        assertEquals(UserStatus.ACTIVE, savedAdmin.getStatus());
        assertEquals("", savedAdmin.getPasswordSalt());
        assertTrue(savedAdmin.getPasswordHash().startsWith("$2a$12$") || savedAdmin.getPasswordHash().startsWith("$2b$12$"));
        assertTrue(passwordEncoder.matches(initialPass, savedAdmin.getPasswordHash()));
    }

    @Test
    void testBootstrapFailsSafelyWhenAdminMissingAndPasswordNotProvided() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);

        AdminBootstrapRunner missingRunner = new AdminBootstrapRunner(userRepository, passwordEncoder, "");
        assertThrows(IllegalStateException.class, () -> missingRunner.run(new DefaultApplicationArguments()));

        AdminBootstrapRunner blankRunner = new AdminBootstrapRunner(userRepository, passwordEncoder, "   ");
        assertThrows(IllegalStateException.class, () -> blankRunner.run(new DefaultApplicationArguments()));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void testBootstrapDoesNotResetExistingAdmin() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(true);

        AdminBootstrapRunner runner = new AdminBootstrapRunner(userRepository, passwordEncoder, "AnotherPassword!123");
        runner.run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any(User.class));
    }
}
