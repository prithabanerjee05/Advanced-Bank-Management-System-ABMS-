package com.bms.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * Transaction entity — maps to the 'transactions' table.
 * Immutable ledger entry for every financial operation.
 */
public class Transaction {

    private int transactionId;
    private String type;           // "DEPOSIT", "WITHDRAWAL", "TRANSFER"
    private BigDecimal amount;
    private Integer fromAccountId; // null for deposits
    private Integer toAccountId;   // null for withdrawals
    private String status;         // "SUCCESS", "FAILED", "QUARANTINED"
    private Double anomalyScore;   // Score from ML model (0.0–1.0), null if not scored
    private String description;
    private Timestamp createdAt;

    // Transient fields for display
    private String fromAccountNumber;
    private String toAccountNumber;

    // === Constructors ===

    public Transaction() {}

    public Transaction(String type, BigDecimal amount, Integer fromAccountId,
                       Integer toAccountId, String status, String description) {
        this.type = type;
        this.amount = amount;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.status = status;
        this.description = description;
    }

    // === Getters & Setters ===

    public int getTransactionId() { return transactionId; }
    public void setTransactionId(int transactionId) { this.transactionId = transactionId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public Integer getFromAccountId() { return fromAccountId; }
    public void setFromAccountId(Integer fromAccountId) { this.fromAccountId = fromAccountId; }

    public Integer getToAccountId() { return toAccountId; }
    public void setToAccountId(Integer toAccountId) { this.toAccountId = toAccountId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Double getAnomalyScore() { return anomalyScore; }
    public void setAnomalyScore(Double anomalyScore) { this.anomalyScore = anomalyScore; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getFromAccountNumber() { return fromAccountNumber; }
    public void setFromAccountNumber(String fromAccountNumber) { this.fromAccountNumber = fromAccountNumber; }

    public String getToAccountNumber() { return toAccountNumber; }
    public void setToAccountNumber(String toAccountNumber) { this.toAccountNumber = toAccountNumber; }

    @Override
    public String toString() {
        return "Transaction{" +
                "transactionId=" + transactionId +
                ", type='" + type + '\'' +
                ", amount=" + amount +
                ", status='" + status + '\'' +
                ", anomalyScore=" + anomalyScore +
                '}';
    }
}
