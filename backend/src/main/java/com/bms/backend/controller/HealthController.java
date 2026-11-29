package com.bms.backend.controller;

import com.bms.backend.client.MLClient;
import com.bms.backend.dto.HealthResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final DataSource dataSource;
    private final MLClient mlClient;

    public HealthController(DataSource dataSource, MLClient mlClient) {
        this.dataSource = dataSource;
        this.mlClient = mlClient;
    }

    @GetMapping
    public ResponseEntity<HealthResponse> getHealth() {
        Map<String, Object> components = new LinkedHashMap<>();

        // Test Database Connectivity without exposing credentials
        boolean dbHealthy = false;
        String dbDetails;
        try (Connection conn = dataSource.getConnection()) {
            dbHealthy = conn.isValid(2);
            dbDetails = dbHealthy ? "Connected (MySQL)" : "Connection invalid";
        } catch (Exception e) {
            dbDetails = "Unreachable: " + e.getClass().getSimpleName();
        }
        components.put("database", Map.of(
                "status", dbHealthy ? "UP" : "DOWN",
                "details", dbDetails
        ));

        // Test ML Service Connectivity
        boolean mlHealthy = mlClient.isHealthy();
        components.put("mlService", Map.of(
                "status", mlHealthy ? "UP" : "DOWN",
                "details", mlHealthy ? "FastAPI Isolation Forest Online" : "FastAPI unreachable (fail-open mode active)"
        ));

        String overallStatus = dbHealthy ? "UP" : "DEGRADED";
        HealthResponse response = new HealthResponse(
                overallStatus,
                "Advanced Bank Management System - Backend API",
                "1.0.0",
                components
        );

        return ResponseEntity.ok(response);
    }
}
