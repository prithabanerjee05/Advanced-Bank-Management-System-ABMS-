package com.bms.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * QuarantineEntry entity — maps to the 'quarantine_queue' table.
 * Represents a flagged transfer awaiting admin review.
 */
public class QuarantineEntry {

    private int quarantineId;
    private int transactionId;
    private int fromAccountId;
    private int toAccountId;
    private BigDecimal amount;
    private double anomalyScore;
    private String featureVector;     // JSON string of the feature vector
    private String resolution;        // "PENDING", "APPROVED", "REJECTED"
    private Integer resolvedBy;       // Admin user_id who resolved
    private Timestamp resolvedAt;
    private String notes;             // Admin notes on resolution
    private Timestamp createdAt;

    // Transient fields for display
    private String fromAccountNumber;
    private String toAccountNumber;
    private String resolvedByUsername;

    // === Constructors ===

    public QuarantineEntry() {
        this.resolution = "PENDING";
    }

    public QuarantineEntry(int transactionId, int fromAccountId, int toAccountId,
                           BigDecimal amount, double anomalyScore, String featureVector) {
        this.transactionId = transactionId;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.anomalyScore = anomalyScore;
        this.featureVector = featureVector;
        this.resolution = "PENDING";
    }

    // === Getters & Setters ===

    public int getQuarantineId() { return quarantineId; }
    public void setQuarantineId(int quarantineId) { this.quarantineId = quarantineId; }

    public int getTransactionId() { return transactionId; }
    public void setTransactionId(int transactionId) { this.transactionId = transactionId; }

    public int getFromAccountId() { return fromAccountId; }
    public void setFromAccountId(int fromAccountId) { this.fromAccountId = fromAccountId; }

    public int getToAccountId() { return toAccountId; }
    public void setToAccountId(int toAccountId) { this.toAccountId = toAccountId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public double getAnomalyScore() { return anomalyScore; }
    public void setAnomalyScore(double anomalyScore) { this.anomalyScore = anomalyScore; }

    public String getFeatureVector() { return featureVector; }
    public void setFeatureVector(String featureVector) { this.featureVector = featureVector; }

    public String getResolution() { return resolution; }
    public void setResolution(String resolution) { this.resolution = resolution; }

    public Integer getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(Integer resolvedBy) { this.resolvedBy = resolvedBy; }

    public Timestamp getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Timestamp resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getFromAccountNumber() { return fromAccountNumber; }
    public void setFromAccountNumber(String fromAccountNumber) { this.fromAccountNumber = fromAccountNumber; }

    public String getToAccountNumber() { return toAccountNumber; }
    public void setToAccountNumber(String toAccountNumber) { this.toAccountNumber = toAccountNumber; }

    public String getResolvedByUsername() { return resolvedByUsername; }
    public void setResolvedByUsername(String resolvedByUsername) { this.resolvedByUsername = resolvedByUsername; }

    @Override
    public String toString() {
        return "QuarantineEntry{" +
                "quarantineId=" + quarantineId +
                ", amount=" + amount +
                ", anomalyScore=" + anomalyScore +
                ", resolution='" + resolution + '\'' +
                '}';
    }
}
