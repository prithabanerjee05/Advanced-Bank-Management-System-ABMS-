package com.bms.backend.dto;

import java.math.BigDecimal;
import java.util.Map;

public class AdminDashboardDto {
    private long totalUsers;
    private long activeUsers;
    private long suspendedUsers;
    private long totalAccounts;
    private BigDecimal totalDepositedFunds;
    private String formattedTotalDepositedFunds;
    private long totalTransactions;
    private long pendingQuarantineCount;
    private long criticalAuditCount;
    private Map<String, Long> transactionsByType;

    public AdminDashboardDto() {}

    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

    public long getActiveUsers() { return activeUsers; }
    public void setActiveUsers(long activeUsers) { this.activeUsers = activeUsers; }

    public long getSuspendedUsers() { return suspendedUsers; }
    public void setSuspendedUsers(long suspendedUsers) { this.suspendedUsers = suspendedUsers; }

    public long getTotalAccounts() { return totalAccounts; }
    public void setTotalAccounts(long totalAccounts) { this.totalAccounts = totalAccounts; }

    public BigDecimal getTotalDepositedFunds() { return totalDepositedFunds; }
    public void setTotalDepositedFunds(BigDecimal totalDepositedFunds) {
        this.totalDepositedFunds = totalDepositedFunds;
        this.formattedTotalDepositedFunds = CurrencyUtils.formatInr(totalDepositedFunds);
    }

    public String getFormattedTotalDepositedFunds() { return formattedTotalDepositedFunds; }
    public void setFormattedTotalDepositedFunds(String formattedTotalDepositedFunds) { this.formattedTotalDepositedFunds = formattedTotalDepositedFunds; }

    public long getTotalTransactions() { return totalTransactions; }
    public void setTotalTransactions(long totalTransactions) { this.totalTransactions = totalTransactions; }

    public long getPendingQuarantineCount() { return pendingQuarantineCount; }
    public void setPendingQuarantineCount(long pendingQuarantineCount) { this.pendingQuarantineCount = pendingQuarantineCount; }

    public long getCriticalAuditCount() { return criticalAuditCount; }
    public void setCriticalAuditCount(long criticalAuditCount) { this.criticalAuditCount = criticalAuditCount; }

    public Map<String, Long> getTransactionsByType() { return transactionsByType; }
    public void setTransactionsByType(Map<String, Long> transactionsByType) { this.transactionsByType = transactionsByType; }
}
