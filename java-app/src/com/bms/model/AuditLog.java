package com.bms.model;

import java.sql.Timestamp;

/**
 * AuditLog entity — maps to the 'audit_log' table.
 * Append-only record for forensic trail of all system events.
 */
public class AuditLog {

    private int logId;
    private Integer userId;        // Actor (null for system events)
    private String action;         // e.g., "LOGIN", "DEPOSIT", "TRANSFER_BLOCKED"
    private String entityType;     // e.g., "ACCOUNT", "TRANSACTION"
    private Integer entityId;      // ID of the affected entity
    private String details;        // JSON-formatted event payload
    private String ipAddress;
    private String severity;       // "INFO", "WARNING", "CRITICAL"
    private Timestamp createdAt;

    // Transient field for display
    private String username;

    // === Constructors ===

    public AuditLog() {
        this.severity = "INFO";
    }

    public AuditLog(Integer userId, String action, String entityType,
                    Integer entityId, String details, String severity) {
        this.userId = userId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
        this.severity = severity;
    }

    // === Getters & Setters ===

    public int getLogId() { return logId; }
    public void setLogId(int logId) { this.logId = logId; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public Integer getEntityId() { return entityId; }
    public void setEntityId(Integer entityId) { this.entityId = entityId; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    @Override
    public String toString() {
        return "AuditLog{" +
                "logId=" + logId +
                ", action='" + action + '\'' +
                ", severity='" + severity + '\'' +
                '}';
    }
}
