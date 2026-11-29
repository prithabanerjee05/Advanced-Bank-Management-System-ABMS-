package com.bms.backend.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * MLClient
 * 
 * Communicates with the FastAPI microservice for Isolation Forest fraud inference.
 * Implements a fail-open policy with a 3-second timeout.
 */
@Component
public class MLClient {

    private static final Logger log = LoggerFactory.getLogger(MLClient.class);

    private final String mlServiceUrl;
    private final int timeoutSeconds;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public MLClient(
            @Value("${ml.service.url:http://localhost:8000}") String mlServiceUrl,
            @Value("${ml.service.timeout-seconds:3}") int timeoutSeconds,
            ObjectMapper objectMapper) {
        this.mlServiceUrl = mlServiceUrl;
        this.timeoutSeconds = timeoutSeconds;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .build();
    }

    public Map<String, Double> predict(Map<String, Double> features) {
        try {
            String jsonPayload = objectMapper.writeValueAsString(features);
            log.info("[ML-CLIENT] Sending prediction request to {}/predict: {}", mlServiceUrl, jsonPayload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(mlServiceUrl + "/predict"))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(response.body());
                Map<String, Double> result = new HashMap<>();
                result.put("anomaly_score", root.path("anomaly_score").asDouble(0.0));
                result.put("is_anomaly", root.path("is_anomaly").asBoolean(false) ? 1.0 : 0.0);
                result.put("raw_score", root.path("raw_score").asDouble(0.0));
                result.put("threshold", root.path("threshold").asDouble(0.70));
                return result;
            } else {
                log.warn("[ML-CLIENT] Non-200 response from ML service: status={}, body={}", response.statusCode(), response.body());
                return null;
            }
        } catch (Exception e) {
            log.error("[ML-CLIENT] ML service unavailable or timed out: {}. Defaulting to fail-open (ALLOW).", e.getMessage());
            return null;
        }
    }

    public boolean isHealthy() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(mlServiceUrl + "/health"))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }
}
