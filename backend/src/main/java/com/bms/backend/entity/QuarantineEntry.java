package com.bms.backend.entity;

import com.bms.backend.model.QuarantineResolution;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "quarantine_queue",
    indexes = {
        @Index(name = "idx_quarantine_resolution", columnList = "resolution"),
        @Index(name = "idx_quarantine_created", columnList = "created_at")
    }
)
public class QuarantineEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quarantine_id")
    private Integer quarantineId;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false, foreignKey = @ForeignKey(name = "fk_quarantine_txn"))
    private Transaction transaction;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "from_account_id", nullable = false, foreignKey = @ForeignKey(name = "fk_quarantine_from"))
    private Account fromAccount;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "to_account_id", nullable = false, foreignKey = @ForeignKey(name = "fk_quarantine_to"))
    private Account toAccount;

    @NotNull
    @DecimalMin(value = "0.01", message = "Amount must be positive")
    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @NotNull
    @Column(name = "anomaly_score", nullable = false)
    private Double anomalyScore;

    @NotNull
    @Column(name = "feature_vector", nullable = false, columnDefinition = "JSON")
    private String featureVector;

    @Enumerated(EnumType.STRING)
    @Column(name = "resolution", nullable = false, length = 20)
    private QuarantineResolution resolution = QuarantineResolution.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by", foreignKey = @ForeignKey(name = "fk_quarantine_resolver"))
    private User resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public QuarantineEntry() {}

    public QuarantineEntry(Transaction transaction, Account fromAccount, Account toAccount,
                           BigDecimal amount, Double anomalyScore, String featureVector) {
        this.transaction = transaction;
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amount = amount;
        this.anomalyScore = anomalyScore;
        this.featureVector = featureVector;
        this.resolution = QuarantineResolution.PENDING;
    }

    public Integer getQuarantineId() { return quarantineId; }
    public void setQuarantineId(Integer quarantineId) { this.quarantineId = quarantineId; }

    public Transaction getTransaction() { return transaction; }
    public void setTransaction(Transaction transaction) { this.transaction = transaction; }

    public Account getFromAccount() { return fromAccount; }
    public void setFromAccount(Account fromAccount) { this.fromAccount = fromAccount; }

    public Account getToAccount() { return toAccount; }
    public void setToAccount(Account toAccount) { this.toAccount = toAccount; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public Double getAnomalyScore() { return anomalyScore; }
    public void setAnomalyScore(Double anomalyScore) { this.anomalyScore = anomalyScore; }

    public String getFeatureVector() { return featureVector; }
    public void setFeatureVector(String featureVector) { this.featureVector = featureVector; }

    public QuarantineResolution getResolution() { return resolution; }
    public void setResolution(QuarantineResolution resolution) { this.resolution = resolution; }

    public User getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(User resolvedBy) { this.resolvedBy = resolvedBy; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
