package com.bms.dao;

import com.bms.model.AuditLog;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AuditLogDAO — Data Access Object for the 'audit_log' table.
 * Append-only operations — no updates or deletes allowed (immutable audit trail).
 */
public class AuditLogDAO {

    /**
     * Append a new entry to the audit log.
     * This is the primary method — called from every banking operation.
     *
     * @param conn       Active database connection
     * @param userId     Actor user ID (null for system events)
     * @param action     Action type (e.g., "LOGIN", "DEPOSIT", "TRANSFER_BLOCKED")
     * @param entityType Entity category (e.g., "ACCOUNT", "TRANSACTION")
     * @param entityId   ID of the affected entity
     * @param details    JSON-formatted event details
     * @param severity   "INFO", "WARNING", or "CRITICAL"
     */
    public void log(Connection conn, Integer userId, String action, String entityType,
                    Integer entityId, String details, String severity) throws SQLException {
        String sql = "INSERT INTO audit_log (user_id, action, entity_type, entity_id, " +
                     "details, ip_address, severity) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, action);
            ps.setString(3, entityType);
            if (entityId != null) {
                ps.setInt(4, entityId);
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setString(5, details);
            ps.setString(6, "127.0.0.1"); // Localhost for desktop app
            ps.setString(7, severity);
            ps.executeUpdate();
        }
    }

    /**
     * Retrieve audit log entries with optional filtering.
     * Returns most recent entries first.
     *
     * @param conn   Active database connection
     * @param limit  Maximum number of entries to return
     * @return List of audit log entries
     */
    public List<AuditLog> getRecentLogs(Connection conn, int limit) throws SQLException {
        String sql = "SELECT a.*, u.username " +
                     "FROM audit_log a " +
                     "LEFT JOIN users u ON a.user_id = u.user_id " +
                     "ORDER BY a.created_at DESC LIMIT ?";
        List<AuditLog> logs = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
        }
        return logs;
    }

    /**
     * Get audit logs filtered by severity (for admin dashboard).
     */
    public List<AuditLog> getLogsBySeverity(Connection conn, String severity, int limit)
            throws SQLException {
        String sql = "SELECT a.*, u.username " +
                     "FROM audit_log a " +
                     "LEFT JOIN users u ON a.user_id = u.user_id " +
                     "WHERE a.severity = ? " +
                     "ORDER BY a.created_at DESC LIMIT ?";
        List<AuditLog> logs = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, severity);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
        }
        return logs;
    }

    /**
     * Get audit logs for a specific user.
     */
    public List<AuditLog> getLogsByUserId(Connection conn, int userId, int limit)
            throws SQLException {
        String sql = "SELECT a.*, u.username " +
                     "FROM audit_log a " +
                     "LEFT JOIN users u ON a.user_id = u.user_id " +
                     "WHERE a.user_id = ? " +
                     "ORDER BY a.created_at DESC LIMIT ?";
        List<AuditLog> logs = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
        }
        return logs;
    }

    /**
     * Map a ResultSet row to an AuditLog object.
     */
    private AuditLog mapRow(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setLogId(rs.getInt("log_id"));
        int uid = rs.getInt("user_id");
        log.setUserId(rs.wasNull() ? null : uid);
        log.setAction(rs.getString("action"));
        log.setEntityType(rs.getString("entity_type"));
        int eid = rs.getInt("entity_id");
        log.setEntityId(rs.wasNull() ? null : eid);
        log.setDetails(rs.getString("details"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setSeverity(rs.getString("severity"));
        log.setCreatedAt(rs.getTimestamp("created_at"));
        try {
            log.setUsername(rs.getString("username"));
        } catch (SQLException ignored) {}
        return log;
    }
}
