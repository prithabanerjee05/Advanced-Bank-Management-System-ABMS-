package com.bms.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

/**
 * Account entity — maps to the 'accounts' table.
 * Represents a bank account with balance tracking and status management.
 */
public class Account {

    private int accountId;
    private int userId;
    private String accountNumber;    // e.g., "ACC-100001"
    private BigDecimal balance;
    private String currency;         // Default: "USD"
    private String status;           // "ACTIVE", "FROZEN", or "CLOSED"
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Transient field — populated from JOIN queries for display
    private String ownerName;

    // === Constructors ===

    public Account() {
        this.balance = BigDecimal.ZERO;
        this.currency = "USD";
        this.status = "ACTIVE";
    }

    public Account(int userId, String accountNumber, BigDecimal balance) {
        this.userId = userId;
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.currency = "USD";
        this.status = "ACTIVE";
    }

    // === Getters & Setters ===

    public int getAccountId() { return accountId; }
    public void setAccountId(int accountId) { this.accountId = accountId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    @Override
    public String toString() {
        return "Account{" +
                "accountId=" + accountId +
                ", accountNumber='" + accountNumber + '\'' +
                ", balance=" + balance +
                ", status='" + status + '\'' +
                '}';
    }
}
