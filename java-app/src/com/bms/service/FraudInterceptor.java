package com.bms.service;

import com.bms.client.MLClient;
import com.bms.dao.*;
import com.bms.model.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

/**
 * FraudInterceptor — The ML Anomaly Interception Pipeline.
 * 
 * This is the bridge between the Java transaction engine and the Python ML service.
 * It intercepts transfer requests, gathers telemetry, queries the ML model, and
 * decides whether to commit or quarantine the transaction.
 * 
 * Pipeline:
 *   1. PAUSE  — Intercept transfer before DB commit
 *   2. GATHER — Query historical data to build feature vector
 *   3. TRANSMIT — Send features to FastAPI /predict endpoint
 *   4. DECIDE — Commit if normal, rollback & quarantine if anomalous
 */
public class FraudInterceptor {

    // Anomaly score threshold — scores >= this trigger quarantine
    private static final double QUARANTINE_THRESHOLD = 0.7;

    private final MLClient mlClient;
    private final TransactionDAO transactionDAO;
    private final QuarantineDAO quarantineDAO;
    private final AuditLogDAO auditLogDAO;

    public FraudInterceptor() {
        this.mlClient = new MLClient();
        this.transactionDAO = new TransactionDAO();
        this.quarantineDAO = new QuarantineDAO();
        this.auditLogDAO = new AuditLogDAO();
    }

    /**
     * Intercept and evaluate a transfer for fraud.
     * 
     * This method is called WITHIN the transaction lifecycle, after balance
     * mutations are staged but BEFORE the transaction is committed.
     *
     * @param conn            Active database connection (with staged changes)
     * @param fromAccountId   Sender's account ID
     * @param toAccountId     Receiver's account ID
     * @param amount          Transfer amount
     * @param userId          The user initiating the transfer
     * @return InterceptResult containing the decision and anomaly score
     */
    public InterceptResult evaluate(Connection conn, int fromAccountId,
                                     int toAccountId, BigDecimal amount,
                                     int userId) {
        System.out.println("[INTERCEPTOR] Evaluating transfer: " + amount +
                " from account " + fromAccountId + " to " + toAccountId);

        try {
            // === STEP 1: GATHER TELEMETRY ===
            Map<String, Double> features = gatherFeatures(conn, fromAccountId, amount);

            // === STEP 2: TRANSMIT TO ML SERVICE ===
            Map<String, Double> prediction = mlClient.predictAnomaly(features);

            // === STEP 3: DECIDE ===
            if (prediction == null) {
                // ML service unavailable — fail-open policy (allow with warning)
                System.out.println("[INTERCEPTOR] ML service unavailable. Allowing transfer (fail-open).");
                auditLogDAO.log(conn, userId, "ML_SERVICE_UNAVAILABLE", "TRANSACTION",
                        null,
                        "{\"action\": \"fail-open\", \"amount\": " + amount + "}",
                        "WARNING");
                return new InterceptResult(false, 0.0, features, "ML service unavailable — allowed by default");
            }

            double anomalyScore = prediction.getOrDefault("anomaly_score", 0.0);
            boolean isAnomaly = prediction.getOrDefault("is_anomaly", 0.0) >= 1.0;

            System.out.println("[INTERCEPTOR] Anomaly score: " + anomalyScore +
                    ", Is anomaly: " + isAnomaly);

            if (isAnomaly || anomalyScore >= QUARANTINE_THRESHOLD) {
                // === QUARANTINE: Flag the transaction ===
                System.out.println("[INTERCEPTOR] *** ANOMALY DETECTED — QUARANTINING ***");
                return new InterceptResult(true, anomalyScore, features,
                        "Anomaly detected (score: " + String.format("%.4f", anomalyScore) + ")");
            } else {
                // === ALLOW: Transaction is normal ===
                System.out.println("[INTERCEPTOR] Transaction appears normal. Allowing.");
                return new InterceptResult(false, anomalyScore, features, "Normal transaction");
            }

        } catch (Exception e) {
            System.err.println("[INTERCEPTOR] Error during evaluation: " + e.getMessage());
            // On error, fail-open (allow the transaction)
            return new InterceptResult(false, 0.0, new HashMap<>(),
                    "Evaluation error — allowed by default: " + e.getMessage());
        }
    }

    /**
     * Gather telemetry features from the database for ML scoring.
     *
     * Features:
     *   - amount_zscore:       How many σ this transfer deviates from account mean
     *   - velocity_1h:         Number of transfers by this account in last 60 minutes
     *   - std_dev_transfers:   Historical σ of the sender's transfer amounts
     *   - ip_locality_score:   Simulated IP locality differential (random for MVP)
     */
    private Map<String, Double> gatherFeatures(Connection conn, int fromAccountId,
                                                BigDecimal amount) throws Exception {
        Map<String, Double> features = new HashMap<>();

        // 1. Historical standard deviation of transfers
        double stdDev = transactionDAO.getTransferStdDev(conn, fromAccountId);
        features.put("std_dev_transfers", stdDev);

        // 2. Transfer velocity — count in last 60 minutes
        int velocity = transactionDAO.countRecentTransfers(conn, fromAccountId, 60);
        features.put("velocity_1h", (double) velocity);

        // 3. Amount z-score — deviation from account's mean transfer
        double mean = transactionDAO.getTransferMean(conn, fromAccountId);
        double amountVal = amount.doubleValue();
        double zScore;
        if (stdDev > 0) {
            zScore = (amountVal - mean) / stdDev;
        } else {
            // No historical transfers — use absolute amount as a rough z-score
            // A transfer >$5000 from an account with no history gets a high z-score
            zScore = amountVal > 5000 ? 3.0 : amountVal / 1000.0;
        }
        features.put("amount_zscore", zScore);

        // 4. IP locality score — simulated for MVP (desktop app has no real IP tracking)
        // In production, this would compare the IP of the current session vs. historical IPs.
        // For now, generate a low value (normal) most of the time.
        double ipScore = Math.random() * 0.3; // 0.0–0.3 range (normal locality)
        features.put("ip_locality_score", ipScore);

        System.out.println("[INTERCEPTOR] Feature vector: " + features);
        return features;
    }

    /**
     * Register a quarantined transaction in the quarantine queue.
     * Called after the main transaction is rolled back.
     *
     * @param conn           Active database connection
     * @param transactionId  ID of the quarantined transaction record
     * @param fromAccountId  Sender's account ID
     * @param toAccountId    Receiver's account ID
     * @param amount         Transfer amount
     * @param anomalyScore   Score from the ML model
     * @param features       Feature vector sent to the ML model
     * @param userId         User who initiated the transfer
     */
    public void quarantine(Connection conn, int transactionId, int fromAccountId,
                           int toAccountId, BigDecimal amount, double anomalyScore,
                           Map<String, Double> features, int userId) throws Exception {
        // Build feature vector JSON
        String featureJson = String.format(
                "{\"amount_zscore\": %.4f, \"velocity_1h\": %.0f, " +
                "\"std_dev_transfers\": %.4f, \"ip_locality_score\": %.4f}",
                features.getOrDefault("amount_zscore", 0.0),
                features.getOrDefault("velocity_1h", 0.0),
                features.getOrDefault("std_dev_transfers", 0.0),
                features.getOrDefault("ip_locality_score", 0.0)
        );

        // Insert into quarantine queue
        QuarantineEntry entry = new QuarantineEntry(
                transactionId, fromAccountId, toAccountId,
                amount, anomalyScore, featureJson
        );
        quarantineDAO.insertEntry(conn, entry);

        // Log to audit trail
        auditLogDAO.log(conn, userId, "TRANSFER_QUARANTINED", "TRANSACTION",
                transactionId,
                "{\"anomaly_score\": " + anomalyScore + ", \"features\": " + featureJson + "}",
                "CRITICAL");

        System.out.println("[INTERCEPTOR] Transaction " + transactionId +
                " quarantined with score " + anomalyScore);
    }

    // =========================================================================
    // Inner class for intercept results
    // =========================================================================

    /**
     * Result of the fraud interception evaluation.
     */
    public static class InterceptResult {
        private final boolean flagged;          // true = anomaly detected → quarantine
        private final double anomalyScore;      // Normalized score [0, 1]
        private final Map<String, Double> features; // Feature vector used
        private final String message;           // Human-readable explanation

        public InterceptResult(boolean flagged, double anomalyScore,
                               Map<String, Double> features, String message) {
            this.flagged = flagged;
            this.anomalyScore = anomalyScore;
            this.features = features;
            this.message = message;
        }

        public boolean isFlagged() { return flagged; }
        public double getAnomalyScore() { return anomalyScore; }
        public Map<String, Double> getFeatures() { return features; }
        public String getMessage() { return message; }
    }
}
