package com.bms.dao;

import com.bms.model.Transaction;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * TransactionDAO — Data Access Object for the 'transactions' table.
 * Creates immutable ledger entries and provides query methods for history.
 */
public class TransactionDAO {

    /**
     * Insert a new transaction record into the immutable ledger.
     * Returns the generated transaction_id.
     */
    public int insertTransaction(Connection conn, Transaction txn) throws SQLException {
        String sql = "INSERT INTO transactions (type, amount, from_account_id, to_account_id, " +
                     "status, anomaly_score, description) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, txn.getType());
            ps.setBigDecimal(2, txn.getAmount());

            if (txn.getFromAccountId() != null) {
                ps.setInt(3, txn.getFromAccountId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }

            if (txn.getToAccountId() != null) {
                ps.setInt(4, txn.getToAccountId());
            } else {
                ps.setNull(4, Types.INTEGER);
            }

            ps.setString(5, txn.getStatus());

            if (txn.getAnomalyScore() != null) {
                ps.setDouble(6, txn.getAnomalyScore());
            } else {
                ps.setNull(6, Types.DOUBLE);
            }

            ps.setString(7, txn.getDescription());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to insert transaction — no generated key.");
    }

    /**
     * Get transaction history for a specific account (as sender or receiver).
     * Returns most recent transactions first.
     */
    public List<Transaction> getHistoryByAccountId(Connection conn, int accountId, int limit)
            throws SQLException {
        String sql = "SELECT t.*, " +
                     "fa.account_number AS from_acc_num, " +
                     "ta.account_number AS to_acc_num " +
                     "FROM transactions t " +
                     "LEFT JOIN accounts fa ON t.from_account_id = fa.account_id " +
                     "LEFT JOIN accounts ta ON t.to_account_id = ta.account_id " +
                     "WHERE t.from_account_id = ? OR t.to_account_id = ? " +
                     "ORDER BY t.created_at DESC LIMIT ?";
        List<Transaction> txns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setInt(2, accountId);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    txns.add(mapRow(rs));
                }
            }
        }
        return txns;
    }

    /**
     * Count transfers from a specific account within the last N minutes.
     * Used for velocity calculation in fraud detection.
     */
    public int countRecentTransfers(Connection conn, int accountId, int minutes)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM transactions " +
                     "WHERE from_account_id = ? AND type = 'TRANSFER' " +
                     "AND created_at >= DATE_SUB(NOW(), INTERVAL ? MINUTE)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setInt(2, minutes);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    /**
     * Get standard deviation of transfer amounts for a specific account.
     * Used for building the feature vector for ML scoring.
     */
    public double getTransferStdDev(Connection conn, int accountId) throws SQLException {
        String sql = "SELECT COALESCE(STDDEV(amount), 0) FROM transactions " +
                     "WHERE from_account_id = ? AND type = 'TRANSFER' AND status = 'SUCCESS'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }
        return 0.0;
    }

    /**
     * Get mean transfer amount for a specific account.
     * Used for z-score calculation.
     */
    public double getTransferMean(Connection conn, int accountId) throws SQLException {
        String sql = "SELECT COALESCE(AVG(amount), 0) FROM transactions " +
                     "WHERE from_account_id = ? AND type = 'TRANSFER' AND status = 'SUCCESS'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
        }
        return 0.0;
    }

    /**
     * Update transaction status (e.g., from QUARANTINED to SUCCESS).
     */
    public void updateStatus(Connection conn, int transactionId, String status)
            throws SQLException {
        String sql = "UPDATE transactions SET status = ? WHERE transaction_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, transactionId);
            ps.executeUpdate();
        }
    }

    /**
     * Get all transactions (for admin audit view).
     */
    public List<Transaction> getAllTransactions(Connection conn, int limit) throws SQLException {
        String sql = "SELECT t.*, " +
                     "fa.account_number AS from_acc_num, " +
                     "ta.account_number AS to_acc_num " +
                     "FROM transactions t " +
                     "LEFT JOIN accounts fa ON t.from_account_id = fa.account_id " +
                     "LEFT JOIN accounts ta ON t.to_account_id = ta.account_id " +
                     "ORDER BY t.created_at DESC LIMIT ?";
        List<Transaction> txns = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    txns.add(mapRow(rs));
                }
            }
        }
        return txns;
    }

    /**
     * Map a ResultSet row to a Transaction object.
     */
    private Transaction mapRow(ResultSet rs) throws SQLException {
        Transaction txn = new Transaction();
        txn.setTransactionId(rs.getInt("transaction_id"));
        txn.setType(rs.getString("type"));
        txn.setAmount(rs.getBigDecimal("amount"));

        int fromId = rs.getInt("from_account_id");
        txn.setFromAccountId(rs.wasNull() ? null : fromId);

        int toId = rs.getInt("to_account_id");
        txn.setToAccountId(rs.wasNull() ? null : toId);

        txn.setStatus(rs.getString("status"));

        double score = rs.getDouble("anomaly_score");
        txn.setAnomalyScore(rs.wasNull() ? null : score);

        txn.setDescription(rs.getString("description"));
        txn.setCreatedAt(rs.getTimestamp("created_at"));

        // Transient fields from JOINs
        try {
            txn.setFromAccountNumber(rs.getString("from_acc_num"));
            txn.setToAccountNumber(rs.getString("to_acc_num"));
        } catch (SQLException ignored) {
            // These columns may not be present in all queries
        }

        return txn;
    }
}
