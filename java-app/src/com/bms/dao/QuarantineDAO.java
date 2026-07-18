package com.bms.dao;

import com.bms.model.QuarantineEntry;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * QuarantineDAO — Data Access Object for the 'quarantine_queue' table.
 * Manages flagged transfers awaiting admin review.
 */
public class QuarantineDAO {

    /**
     * Insert a new quarantine entry for a flagged transfer.
     */
    public int insertEntry(Connection conn, QuarantineEntry entry) throws SQLException {
        String sql = "INSERT INTO quarantine_queue (transaction_id, from_account_id, " +
                     "to_account_id, amount, anomaly_score, feature_vector) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entry.getTransactionId());
            ps.setInt(2, entry.getFromAccountId());
            ps.setInt(3, entry.getToAccountId());
            ps.setBigDecimal(4, entry.getAmount());
            ps.setDouble(5, entry.getAnomalyScore());
            ps.setString(6, entry.getFeatureVector());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Failed to insert quarantine entry.");
    }

    /**
     * Get all pending quarantine entries (for admin dashboard).
     */
    public List<QuarantineEntry> getPendingEntries(Connection conn) throws SQLException {
        String sql = "SELECT q.*, " +
                     "fa.account_number AS from_acc_num, " +
                     "ta.account_number AS to_acc_num " +
                     "FROM quarantine_queue q " +
                     "JOIN accounts fa ON q.from_account_id = fa.account_id " +
                     "JOIN accounts ta ON q.to_account_id = ta.account_id " +
                     "WHERE q.resolution = 'PENDING' " +
                     "ORDER BY q.created_at DESC";
        return executeQuery(conn, sql);
    }

    /**
     * Get all quarantine entries (including resolved ones).
     */
    public List<QuarantineEntry> getAllEntries(Connection conn) throws SQLException {
        String sql = "SELECT q.*, " +
                     "fa.account_number AS from_acc_num, " +
                     "ta.account_number AS to_acc_num " +
                     "FROM quarantine_queue q " +
                     "JOIN accounts fa ON q.from_account_id = fa.account_id " +
                     "JOIN accounts ta ON q.to_account_id = ta.account_id " +
                     "ORDER BY q.created_at DESC";
        return executeQuery(conn, sql);
    }

    /**
     * Resolve a quarantine entry — approve or reject.
     *
     * @param conn          Active database connection
     * @param quarantineId  ID of the quarantine entry
     * @param resolution    "APPROVED" or "REJECTED"
     * @param adminUserId   ID of the admin performing the action
     * @param notes         Admin notes on the resolution
     */
    public void resolveEntry(Connection conn, int quarantineId, String resolution,
                             int adminUserId, String notes) throws SQLException {
        String sql = "UPDATE quarantine_queue SET resolution = ?, resolved_by = ?, " +
                     "resolved_at = NOW(), notes = ? WHERE quarantine_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resolution);
            ps.setInt(2, adminUserId);
            ps.setString(3, notes);
            ps.setInt(4, quarantineId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Quarantine entry not found: " + quarantineId);
            }
        }
    }

    /**
     * Find a quarantine entry by ID.
     */
    public QuarantineEntry findById(Connection conn, int quarantineId) throws SQLException {
        String sql = "SELECT q.*, " +
                     "fa.account_number AS from_acc_num, " +
                     "ta.account_number AS to_acc_num " +
                     "FROM quarantine_queue q " +
                     "JOIN accounts fa ON q.from_account_id = fa.account_id " +
                     "JOIN accounts ta ON q.to_account_id = ta.account_id " +
                     "WHERE q.quarantine_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quarantineId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Execute a query and return a list of QuarantineEntry objects.
     */
    private List<QuarantineEntry> executeQuery(Connection conn, String sql) throws SQLException {
        List<QuarantineEntry> entries = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                entries.add(mapRow(rs));
            }
        }
        return entries;
    }

    /**
     * Map a ResultSet row to a QuarantineEntry object.
     */
    private QuarantineEntry mapRow(ResultSet rs) throws SQLException {
        QuarantineEntry entry = new QuarantineEntry();
        entry.setQuarantineId(rs.getInt("quarantine_id"));
        entry.setTransactionId(rs.getInt("transaction_id"));
        entry.setFromAccountId(rs.getInt("from_account_id"));
        entry.setToAccountId(rs.getInt("to_account_id"));
        entry.setAmount(rs.getBigDecimal("amount"));
        entry.setAnomalyScore(rs.getDouble("anomaly_score"));
        entry.setFeatureVector(rs.getString("feature_vector"));
        entry.setResolution(rs.getString("resolution"));

        int resolvedBy = rs.getInt("resolved_by");
        entry.setResolvedBy(rs.wasNull() ? null : resolvedBy);

        entry.setResolvedAt(rs.getTimestamp("resolved_at"));
        entry.setNotes(rs.getString("notes"));
        entry.setCreatedAt(rs.getTimestamp("created_at"));

        // Transient fields from JOINs
        try {
            entry.setFromAccountNumber(rs.getString("from_acc_num"));
            entry.setToAccountNumber(rs.getString("to_acc_num"));
        } catch (SQLException ignored) {}

        return entry;
    }
}
