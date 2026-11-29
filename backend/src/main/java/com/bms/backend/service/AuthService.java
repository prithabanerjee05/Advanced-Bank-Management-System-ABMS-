package com.bms.backend.service;

import com.bms.backend.dto.AuthResponse;
import com.bms.backend.dto.LoginRequest;
import com.bms.backend.dto.RegisterRequest;
import com.bms.backend.entity.Account;
import com.bms.backend.entity.User;
import com.bms.backend.exception.BankingException;
import com.bms.backend.model.AccountStatus;
import com.bms.backend.model.AuditSeverity;
import com.bms.backend.model.UserRole;
import com.bms.backend.model.UserStatus;
import com.bms.backend.repository.AccountRepository;
import com.bms.backend.repository.UserRepository;
import com.bms.backend.security.JwtService;
import com.bms.backend.security.LegacySaltedSha256PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Random;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final LegacySaltedSha256PasswordEncoder legacyPasswordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final Random random = new Random();

    public AuthService(
            UserRepository userRepository,
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            LegacySaltedSha256PasswordEncoder legacyPasswordEncoder,
            JwtService jwtService,
            AuditService auditService) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.legacyPasswordEncoder = legacyPasswordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String clientIp) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElse(null);

        if (user == null) {
            auditService.log(null, "LOGIN_FAILED", "USER", null,
                    "{\"reason\": \"User not found\", \"username\": \"" + request.getUsername() + "\"}", clientIp, AuditSeverity.WARNING);
            throw new BankingException("Invalid username or password.");
        }

        if (user.getStatus() == UserStatus.SUSPENDED) {
            auditService.log(user, "LOGIN_BLOCKED", "USER", user.getUserId(),
                    "{\"reason\": \"Account suspended\"}", clientIp, AuditSeverity.WARNING);
            throw new BankingException("Your account is suspended. Please contact bank administration.");
        }

        boolean passwordValid = false;
        boolean isLegacy = false;
        String storedHash = user.getPasswordHash();

        if (storedHash != null && (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$"))) {
            // BCrypt account verification
            passwordValid = passwordEncoder.matches(request.getPassword(), storedHash);
        } else {
            // Legacy salted SHA-256 verification
            passwordValid = legacyPasswordEncoder.verifyHash(
                    request.getPassword(), user.getPasswordSalt(), storedHash);
            isLegacy = true;
        }

        if (!passwordValid) {
            auditService.log(user, "LOGIN_FAILED", "USER", user.getUserId(),
                    "{\"reason\": \"Invalid password\"}", clientIp, AuditSeverity.WARNING);
            throw new BankingException("Invalid username or password.");
        }

        // Automatic transparent upgrade: If successfully verified via legacy SHA-256, upgrade to BCrypt (cost factor 12)
        if (isLegacy) {
            String newBcryptHash = passwordEncoder.encode(request.getPassword());
            user.setPasswordHash(newBcryptHash);
            user.setPasswordSalt(""); // Satisfies NOT NULL constraint with empty string for BCrypt
            userRepository.save(user);
            auditService.log(user, "PASSWORD_UPGRADED_BCRYPT", "USER", user.getUserId(),
                    "{\"reason\": \"Transparent migration from SHA-256 to BCrypt\"}", clientIp, AuditSeverity.INFO);
        }

        auditService.log(user, "LOGIN_SUCCESS", "USER", user.getUserId(),
                "{\"role\": \"" + user.getRole() + "\"}", clientIp, AuditSeverity.INFO);

        String token = jwtService.generateToken(user.getUsername(), user.getUserId(), user.getRole().name());
        return new AuthResponse(token, user.getUserId(), user.getUsername(), user.getRole().name(), user.getFullName());
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, String clientIp) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BankingException("Username already exists.");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BankingException("Email already registered.");
        }

        // New registrations always use BCrypt (factor 12)
        String passwordHash = passwordEncoder.encode(request.getPassword());
        String salt = ""; // Empty string satisfies NOT NULL constraint for BCrypt-hashed records

        User user = new User(
                request.getUsername(), passwordHash, salt,
                UserRole.CUSTOMER, request.getFullName(), request.getEmail());
        user.setPhone(request.getPhone());
        user.setGovernmentId(request.getGovernmentId());
        user.setAddress(request.getAddress());
        user.setStatus(UserStatus.ACTIVE);

        User savedUser = userRepository.save(user);

        // Create default INR bank account for the newly registered customer
        String accountNumber = generateUniqueAccountNumber();
        Account account = new Account(savedUser, accountNumber, BigDecimal.ZERO, "INR", AccountStatus.ACTIVE);
        accountRepository.save(account);

        auditService.log(savedUser, "USER_REGISTERED", "USER", savedUser.getUserId(),
                "{\"account_number\": \"" + accountNumber + "\", \"currency\": \"INR\"}", clientIp, AuditSeverity.INFO);

        String token = jwtService.generateToken(savedUser.getUsername(), savedUser.getUserId(), savedUser.getRole().name());
        return new AuthResponse(token, savedUser.getUserId(), savedUser.getUsername(), savedUser.getRole().name(), savedUser.getFullName());
    }

    private String generateUniqueAccountNumber() {
        String accNum;
        do {
            accNum = "ACC-" + (100000 + random.nextInt(900000));
        } while (accountRepository.findByAccountNumber(accNum).isPresent());
        return accNum;
    }
}
