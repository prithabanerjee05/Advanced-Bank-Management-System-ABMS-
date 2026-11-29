package com.bms.backend.service;

import com.bms.backend.client.MLClient;
import com.bms.backend.entity.Account;
import com.bms.backend.entity.AuditLog;
import com.bms.backend.entity.QuarantineEntry;
import com.bms.backend.entity.Transaction;
import com.bms.backend.model.AuditSeverity;
import com.bms.backend.repository.AuditLogRepository;
import com.bms.backend.repository.QuarantineEntryRepository;
import com.bms.backend.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FraudInterceptorService
 * 
 * Extracts exact 4 features matching ml-service/main.py:
 * 1. amount_zscore
 * 2. velocity_1h
 * 3. std_dev_transfers
 * 4. ip_locality_score
 * 
 * Failure policy:
 * If the ML service is down or times out, the transfer is ALLOWED (fail-open)
 * to prevent bank-wide denial of service, but explicitly logged as unverified
 * with anomaly_score = null (not falsely claiming it passed inspection).
 */
@Service
public class FraudInterceptorService {

    private static final Logger log = LoggerFactory.getLogger(FraudInterceptorService.class);
    private static final double DEFAULT_THRESHOLD = 0.70;

    private final MLClient mlClient;
    private final TransactionRepository transactionRepository;
    private final QuarantineEntryRepository quarantineEntryRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public FraudInterceptorService(
            MLClient mlClient,
            TransactionRepository transactionRepository,
            QuarantineEntryRepository quarantineEntryRepository,
            AuditLogRepository auditLogRepository,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.mlClient = mlClient;
        this.transactionRepository = transactionRepository;
        this.quarantineEntryRepository = quarantineEntryRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public InterceptResult evaluate(Account fromAccount, BigDecimal amount, String clientIp) {
        Map<String, Double> features = extractFeatures(fromAccount, amount, clientIp);
        try {
            Map<String, Double> prediction = mlClient.predict(features);

            if (prediction == null) {
                // Documented failure policy: Fail-open with explicit UNVERIFIED score (null)
                log.warn("[FRAUD-INTERCEPTOR] ML service unavailable. Allowing transfer under fail-open policy with UNVERIFIED status.");
                return new InterceptResult(false, null, false, features, "ML service unreachable — processed under fail-open policy");
            }

            double anomalyScore = prediction.getOrDefault("anomaly_score", 0.0);
            double threshold = prediction.getOrDefault("threshold", DEFAULT_THRESHOLD);
            boolean flagged = anomalyScore >= threshold;

            String message = flagged
                    ? String.format("Transfer flagged as anomalous (anomaly_score: %.3f >= threshold: %.2f)", anomalyScore, threshold)
                    : String.format("Transfer evaluated normal (anomaly_score: %.3f < threshold: %.2f)", anomalyScore, threshold);

            return new InterceptResult(flagged, anomalyScore, true, features, message);
        } catch (Exception e) {
            log.error("[FRAUD-INTERCEPTOR] Error during fraud evaluation: {}", e.getMessage(), e);
            return new InterceptResult(false, null, false, features, "Fraud evaluation exception — allowed unverified under fail-open");
        }
    }

    @Transactional
    public void recordQuarantine(Transaction transaction, Account fromAccount, Account toAccount,
                                 BigDecimal amount, Double anomalyScore, Map<String, Double> features, String clientIp) {
        try {
            String featureJson = objectMapper.writeValueAsString(features);
            QuarantineEntry entry = new QuarantineEntry(
                    transaction, fromAccount, toAccount, amount, anomalyScore != null ? anomalyScore : 1.0, featureJson);
            quarantineEntryRepository.save(entry);

            auditService.log(fromAccount.getUser(), "TRANSFER_QUARANTINED", "TRANSACTION",
                    transaction.getTransactionId(), featureJson, clientIp, AuditSeverity.CRITICAL);
            log.warn("[FRAUD-INTERCEPTOR] Transaction {} placed in quarantine queue with anomaly score {}",
                    transaction.getTransactionId(), anomalyScore);
        } catch (Exception e) {
            log.error("[FRAUD-INTERCEPTOR] Failed to record quarantine entry: {}", e.getMessage(), e);
        }
    }

    private Map<String, Double> extractFeatures(Account fromAccount, BigDecimal amount, String clientIp) {
        Map<String, Double> features = new HashMap<>();
        Integer accountId = fromAccount.getAccountId();

        // 1. Historical standard deviation of transfers
        double stdDev = transactionRepository.getTransferStdDev(accountId);
        features.put("std_dev_transfers", stdDev);

        // 2. Velocity: transfer count in last 60 minutes
        int velocity = transactionRepository.countRecentTransfers(accountId, 60);
        features.put("velocity_1h", (double) velocity);

        // 3. Amount z-score
        double mean = transactionRepository.getTransferMean(accountId);
        double amountVal = amount.doubleValue();
        double zScore;
        if (stdDev > 0) {
            zScore = (amountVal - mean) / stdDev;
        } else {
            // Cold-start account: transfers > 50,000 INR receive elevated z-scores
            zScore = amountVal > 50000 ? 3.0 : amountVal / 10000.0;
        }
        features.put("amount_zscore", zScore);

        // 4. IP Locality Score: Deterministic evaluation based on historical user login/audit IPs
        double ipLocalityScore = computeIpLocalityScore(fromAccount.getUser().getUserId(), clientIp);
        features.put("ip_locality_score", ipLocalityScore);

        return features;
    }

    /**
     * Computes deterministic IP locality differential:
     * Compares clientIp with the user's historical audit log IPs.
     * 0.05 = Same IP/subnet seen before (trusted locality)
     * 0.85 = Completely unseen / distinct external IP address (suspicious locality differential)
     */
    private double computeIpLocalityScore(Integer userId, String clientIp) {
        if (clientIp == null || clientIp.isBlank() || isLocalIp(clientIp)) {
            return 0.05;
        }

        try {
            List<AuditLog> pastLogs = auditLogRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 20));
            boolean knownIp = pastLogs.stream()
                    .filter(log -> log.getUser() != null && log.getUser().getUserId().equals(userId))
                    .map(AuditLog::getIpAddress)
                    .anyMatch(ip -> ip != null && ip.equals(clientIp));

            return knownIp ? 0.05 : 0.85;
        } catch (Exception e) {
            return 0.20;
        }
    }

    private boolean isLocalIp(String ip) {
        return ip.equals("127.0.0.1") || ip.equals("0:0:0:0:0:0:0:1") || ip.startsWith("192.168.") || ip.startsWith("10.");
    }

    public static class InterceptResult {
        private final boolean flagged;
        private final Double anomalyScore;
        private final boolean verified;
        private final Map<String, Double> features;
        private final String message;

        public InterceptResult(boolean flagged, Double anomalyScore, boolean verified, Map<String, Double> features, String message) {
            this.flagged = flagged;
            this.anomalyScore = anomalyScore;
            this.verified = verified;
            this.features = features;
            this.message = message;
        }

        public boolean isFlagged() { return flagged; }
        public Double getAnomalyScore() { return anomalyScore; }
        public boolean isVerified() { return verified; }
        public Map<String, Double> getFeatures() { return features; }
        public String getMessage() { return message; }
    }
}
