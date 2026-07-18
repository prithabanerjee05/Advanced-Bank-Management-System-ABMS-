package com.bms.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * MLClient — HTTP client for communicating with the Python FastAPI ML microservice.
 * 
 * Sends transaction feature vectors to the /predict endpoint and parses
 * the anomaly score response. Uses JDK 11+ HttpClient (no external libraries).
 * 
 * Configuration:
 *   ML_SERVICE_URL — Base URL of the FastAPI service (default: http://localhost:8000)
 *   TIMEOUT_SECONDS — HTTP request timeout (default: 3 seconds)
 */
public class MLClient {

    private static final String ML_SERVICE_URL = "http://localhost:8000";
    private static final int TIMEOUT_SECONDS = 3;

    private final HttpClient httpClient;

    public MLClient() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .build();
    }

    /**
     * Send a feature vector to the ML service for anomaly prediction.
     *
     * @param features Map of feature names to values:
     *                 - "amount_zscore": z-score of the transfer amount
     *                 - "velocity_1h": number of transfers in the last hour
     *                 - "std_dev_transfers": historical σ of transfer amounts
     *                 - "ip_locality_score": IP locality differential [0,1]
     * @return Map containing:
     *         - "anomaly_score": normalized score [0,1] (higher = more anomalous)
     *         - "is_anomaly": 1.0 if anomalous, 0.0 if normal
     *         Returns null if the ML service is unavailable.
     */
    public Map<String, Double> predictAnomaly(Map<String, Double> features) {
        try {
            // Build JSON payload manually (avoid external JSON library dependency)
            String jsonPayload = String.format(
                "{\"amount_zscore\": %f, \"velocity_1h\": %f, " +
                "\"std_dev_transfers\": %f, \"ip_locality_score\": %f}",
                features.getOrDefault("amount_zscore", 0.0),
                features.getOrDefault("velocity_1h", 0.0),
                features.getOrDefault("std_dev_transfers", 0.0),
                features.getOrDefault("ip_locality_score", 0.0)
            );

            System.out.println("[ML-CLIENT] Sending prediction request: " + jsonPayload);

            // Build HTTP request
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ML_SERVICE_URL + "/predict"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            // Send request and get response
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return parseResponse(response.body());
            } else {
                System.err.println("[ML-CLIENT] Non-200 response: " + response.statusCode());
                System.err.println("[ML-CLIENT] Body: " + response.body());
                return null;
            }

        } catch (Exception e) {
            System.err.println("[ML-CLIENT] ML service unavailable: " + e.getMessage());
            System.err.println("[ML-CLIENT] Defaulting to ALLOW (fail-open policy).");
            return null; // Fail-open: allow transaction if ML service is down
        }
    }

    /**
     * Check if the ML service is healthy and ready.
     *
     * @return true if the service responds with status 200 on /health
     */
    public boolean isHealthy() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ML_SERVICE_URL + "/health"))
                    .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Parse the JSON response from the ML service.
     * Simple manual JSON parsing to avoid external library dependency.
     *
     * Expected format:
     *   {"anomaly_score": 0.85, "is_anomaly": true, "raw_score": -0.12, "threshold": 0.7}
     */
    private Map<String, Double> parseResponse(String json) {
        Map<String, Double> result = new HashMap<>();

        try {
            // Extract anomaly_score
            double anomalyScore = extractDouble(json, "anomaly_score");
            result.put("anomaly_score", anomalyScore);

            // Extract is_anomaly (convert boolean to double)
            boolean isAnomaly = json.contains("\"is_anomaly\": true") ||
                                json.contains("\"is_anomaly\":true");
            result.put("is_anomaly", isAnomaly ? 1.0 : 0.0);

            // Extract raw_score
            double rawScore = extractDouble(json, "raw_score");
            result.put("raw_score", rawScore);

            // Extract threshold
            double threshold = extractDouble(json, "threshold");
            result.put("threshold", threshold);

            System.out.println("[ML-CLIENT] Prediction result: anomaly_score=" +
                    anomalyScore + ", is_anomaly=" + isAnomaly);

        } catch (Exception e) {
            System.err.println("[ML-CLIENT] Failed to parse response: " + json);
            result.put("anomaly_score", 0.0);
            result.put("is_anomaly", 0.0);
        }

        return result;
    }

    /**
     * Extract a double value from a JSON string by key name.
     * Simple parsing — works for flat JSON objects.
     */
    private double extractDouble(String json, String key) {
        String search = "\"" + key + "\"";
        int keyIndex = json.indexOf(search);
        if (keyIndex == -1) return 0.0;

        int colonIndex = json.indexOf(":", keyIndex);
        if (colonIndex == -1) return 0.0;

        // Find the start of the number
        int start = colonIndex + 1;
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '\t')) {
            start++;
        }

        // Find the end of the number
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) ||
                json.charAt(end) == '.' || json.charAt(end) == '-' || json.charAt(end) == 'e' ||
                json.charAt(end) == 'E' || json.charAt(end) == '+')) {
            end++;
        }

        if (start == end) return 0.0;
        return Double.parseDouble(json.substring(start, end));
    }
}
