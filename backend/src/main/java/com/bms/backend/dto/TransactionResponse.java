package com.bms.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionResponse {
    private boolean success;
    private String message;
    private Integer transactionId;
    private boolean quarantined;
    private Double anomalyScore;
    private BigDecimal newBalance;
    private String formattedNewBalance;
    private LocalDateTime timestamp = LocalDateTime.now();

    public TransactionResponse() {}

    public TransactionResponse(boolean success, String message, Integer transactionId) {
        this(success, message, transactionId, false, null, null);
    }

    public TransactionResponse(boolean success, String message, Integer transactionId,
                               boolean quarantined, Double anomalyScore, BigDecimal newBalance) {
        this.success = success;
        this.message = message;
        this.transactionId = transactionId;
        this.quarantined = quarantined;
        this.anomalyScore = anomalyScore;
        this.newBalance = newBalance;
        if (newBalance != null) {
            this.formattedNewBalance = CurrencyUtils.formatInr(newBalance);
        }
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Integer getTransactionId() { return transactionId; }
    public void setTransactionId(Integer transactionId) { this.transactionId = transactionId; }

    public boolean isQuarantined() { return quarantined; }
    public void setQuarantined(boolean quarantined) { this.quarantined = quarantined; }

    public Double getAnomalyScore() { return anomalyScore; }
    public void setAnomalyScore(Double anomalyScore) { this.anomalyScore = anomalyScore; }

    public BigDecimal getNewBalance() { return newBalance; }
    public void setNewBalance(BigDecimal newBalance) {
        this.newBalance = newBalance;
        if (newBalance != null) {
            this.formattedNewBalance = CurrencyUtils.formatInr(newBalance);
        }
    }

    public String getFormattedNewBalance() { return formattedNewBalance; }
    public void setFormattedNewBalance(String formattedNewBalance) { this.formattedNewBalance = formattedNewBalance; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
