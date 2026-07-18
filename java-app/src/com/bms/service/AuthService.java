package com.bms.service;

import com.bms.dao.AuditLogDAO;
import com.bms.dao.UserDAO;
import com.bms.dao.AccountDAO;
import com.bms.db.DatabaseManager;
import com.bms.model.User;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.util.Base64;

/**
 * AuthService — Handles user authentication, registration, and credential management.
 * 
 * Security:
 *   - Passwords are hashed using SHA-256 with a random salt
 *   - Salt is generated using SecureRandom (cryptographically strong)
 *   - Plaintext passwords are never stored or logged
 */
public class AuthService {

    private final UserDAO userDAO = new UserDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    /**
     * Authenticate a user by username and plaintext password.
     *
     * @param username  The username to authenticate
     * @param password  The plaintext password
     * @return The User object if authentication succeeds, null otherwise
     */
    public User login(String username, String password) {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();
            User user = userDAO.findByUsername(conn, username);

            if (user == null) {
                // Log failed login attempt (user not found)
                auditLogDAO.log(conn, null, "LOGIN_FAILED", "USER", null,
                        "{\"reason\": \"User not found\", \"username\": \"" + username + "\"}",
                        "WARNING");
                conn.commit();
                return null;
            }

            // Check if user is suspended
            if ("SUSPENDED".equals(user.getStatus())) {
                auditLogDAO.log(conn, user.getUserId(), "LOGIN_BLOCKED", "USER",
                        user.getUserId(),
                        "{\"reason\": \"Account suspended\"}", "WARNING");
                conn.commit();
                return null;
            }

            // Verify password
            String computedHash = hashPassword(password, user.getPasswordSalt());
            if (computedHash.equals(user.getPasswordHash())) {
                // Log successful login
                auditLogDAO.log(conn, user.getUserId(), "LOGIN_SUCCESS", "USER",
                        user.getUserId(), "{\"role\": \"" + user.getRole() + "\"}", "INFO");
                conn.commit();
                return user;
            } else {
                // Log failed login attempt (wrong password)
                auditLogDAO.log(conn, user.getUserId(), "LOGIN_FAILED", "USER",
                        user.getUserId(),
                        "{\"reason\": \"Invalid password\"}", "WARNING");
                conn.commit();
                return null;
            }
        } catch (Exception e) {
            DatabaseManager.rollbackTransaction(conn);
            System.err.println("[AUTH] Login error: " + e.getMessage());
            return null;
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    /**
     * Register a new customer with KYC data and create their bank account.
     *
     * @param username     Desired username
     * @param password     Plaintext password (will be hashed)
     * @param fullName     Customer's full legal name
     * @param email        Email address
     * @param phone        Phone number
     * @param governmentId Government-issued ID number
     * @param address      Residential address
     * @return The created User object, or null if registration fails
     */
    public User register(String username, String password, String fullName,
                         String email, String phone, String governmentId, String address) {
        Connection conn = null;
        try {
            conn = DatabaseManager.getInstance().getConnection();

            // Check if username already exists
            if (userDAO.usernameExists(conn, username)) {
                System.out.println("[AUTH] Registration failed: Username already exists.");
                return null;
            }

            // Generate salt and hash password
            String salt = generateSalt();
            String passwordHash = hashPassword(password, salt);

            // Create user object
            User user = new User(username, passwordHash, salt, "CUSTOMER", fullName, email);
            user.setPhone(phone);
            user.setGovernmentId(governmentId);
            user.setAddress(address);

            // Insert user into database
            int userId = userDAO.insertUser(conn, user);
            user.setUserId(userId);

            // Create a bank account with initial balance of $0.00
            int accountId = accountDAO.createAccount(conn, userId, BigDecimal.ZERO);

            // Log the registration
            auditLogDAO.log(conn, userId, "USER_REGISTERED", "USER", userId,
                    "{\"username\": \"" + username + "\", \"accountId\": " + accountId + "}",
                    "INFO");

            conn.commit();
            System.out.println("[AUTH] User registered: " + username + " (Account created)");
            return user;

        } catch (Exception e) {
            DatabaseManager.rollbackTransaction(conn);
            System.err.println("[AUTH] Registration error: " + e.getMessage());
            return null;
        } finally {
            DatabaseManager.closeConnection(conn);
        }
    }

    /**
     * Hash a password using SHA-256 with the provided salt.
     *
     * @param password  Plaintext password
     * @param salt      Random salt string
     * @return Hexadecimal SHA-256 hash string
     */
    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String salted = salt + password;
            byte[] hash = digest.digest(salted.getBytes(StandardCharsets.UTF_8));

            // Convert to hex string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Generate a cryptographically secure random salt.
     *
     * @return Base64-encoded salt string
     */
    private String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] saltBytes = new byte[16];
        random.nextBytes(saltBytes);
        return Base64.getEncoder().encodeToString(saltBytes);
    }
}
