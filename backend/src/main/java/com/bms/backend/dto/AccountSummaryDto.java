package com.bms.backend.dto;

import java.math.BigDecimal;

public class AccountSummaryDto {
    private Integer accountId;
    private String accountNumber;
    private BigDecimal balance;
    private String formattedBalance;
    private String currency;
    private String status;
    private String ownerName;

    public AccountSummaryDto() {}

    public AccountSummaryDto(Integer accountId, String accountNumber, BigDecimal balance,
                             String currency, String status, String ownerName) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.currency = currency;
        this.formattedBalance = CurrencyUtils.formatInr(balance);
        this.status = status;
        this.ownerName = ownerName;
    }

    public Integer getAccountId() { return accountId; }
    public void setAccountId(Integer accountId) { this.accountId = accountId; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { 
        this.balance = balance;
        this.formattedBalance = CurrencyUtils.formatInr(balance);
    }

    public String getFormattedBalance() { return formattedBalance; }
    public void setFormattedBalance(String formattedBalance) { this.formattedBalance = formattedBalance; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
}
