package com.bms.dao;

import com.bms.model.Account;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AccountDAO — Data Access Object for the 'accounts' table.
 * Supports row-level locking via SELECT ... FOR UPDATE for ACID transfers.
 */
public class AccountDAO {

    /**
     * Get an account by ID with a row-level lock (SELECT ... FOR UPDATE).
     * This prevents concurrent modifications during a transaction.
     *
     * CRITICAL: Must be called within an active transaction (autoCommit=false).
     */
    public Account getForUpdate(Connection conn, int accountId) throws SQLException {
        String sql = "SELECT * FROM accounts WHERE account_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Find account by account number (no lock — for lookups).
     */
    public Account findByAccountNumber(Connection conn, String accountNumber) throws SQLException {
        String sql = "SELECT * FROM accounts WHERE account_number = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Find all accounts belonging to a user.
     */
    public List<Account> findByUserId(Connection conn, int userId) throws SQLException {
        String sql = "SELECT * FROM accounts WHERE user_id = ?";
        List<Account> accounts = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    accounts.add(mapRow(rs));
                }
            }
        }
        return accounts;
    }

    /**
     * Create a new account for a user.
     * Generates an account number in the format ACC-XXXXXX.
     */
    public int createAccount(Connection conn, int userId, BigDecimal initialBalance) throws SQLException {
        // Generate next account number
        String nextNum = generateAccountNumber(conn);

        String sql = "INSERT INTO accounts (user_id, account_number, balance) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, nextNum);
            ps.setBigDecimal(3, initialBalance);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to create account — no generated key.");
    }

    /**
     * Update account balance directly.
     * Use within a locked transaction only.
     */
    public void updateBalance(Connection conn, int accountId, BigDecimal newBalance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE account_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, newBalance);
            ps.setInt(2, accountId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Account not found: " + accountId);
            }
        }
    }

    /**
     * Update account status (ACTIVE / FROZEN / CLOSED).
     */
    public void updateStatus(Connection conn, int accountId, String status) throws SQLException {
        String sql = "UPDATE accounts SET status = ? WHERE account_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }

    /**
     * Get all accounts with owner names (for admin view).
     */
    public List<Account> findAllWithOwners(Connection conn) throws SQLException {
        String sql = "SELECT a.*, u.full_name AS owner_name " +
                     "FROM accounts a JOIN users u ON a.user_id = u.user_id " +
                     "ORDER BY a.created_at DESC";
        List<Account> accounts = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Account acc = mapRow(rs);
                acc.setOwnerName(rs.getString("owner_name"));
                accounts.add(acc);
            }
        }
        return accounts;
    }

    /**
     * Generate the next sequential account number.
     */
    private String generateAccountNumber(Connection conn) throws SQLException {
        String sql = "SELECT MAX(CAST(SUBSTRING(account_number, 5) AS UNSIGNED)) FROM accounts";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int maxNum = rs.getInt(1);
                return String.format("ACC-%06d", maxNum + 1);
            }
        }
        return "ACC-100001";
    }

    /**
     * Map a ResultSet row to an Account object.
     */
    private Account mapRow(ResultSet rs) throws SQLException {
        Account acc = new Account();
        acc.setAccountId(rs.getInt("account_id"));
        acc.setUserId(rs.getInt("user_id"));
        acc.setAccountNumber(rs.getString("account_number"));
        acc.setBalance(rs.getBigDecimal("balance"));
        acc.setCurrency(rs.getString("currency"));
        acc.setStatus(rs.getString("status"));
        acc.setCreatedAt(rs.getTimestamp("created_at"));
        acc.setUpdatedAt(rs.getTimestamp("updated_at"));
        return acc;
    }
}
