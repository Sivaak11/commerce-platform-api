package com.commerce.controller;

import com.commerce.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
@RequiredArgsConstructor
@Tag(name = "Health", description = "Service health check endpoint")
public class HealthCheckController {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    @GetMapping
    @Operation(summary = "Check status of the Spring Boot commerce backend and live database connection")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("status", "UP");
        status.put("service", "commerce-platform-service");
        status.put("version", "1.0.0");

        try (Connection conn = dataSource.getConnection()) {
            Integer ping = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            String dbProduct = conn.getMetaData().getDatabaseProductName();
            String dbVersion = conn.getMetaData().getDatabaseProductVersion();
            status.put("database", dbProduct + " " + dbVersion);
            status.put("dbConnected", ping != null && ping == 1);
        } catch (Exception ex) {
            status.put("status", "DOWN");
            status.put("database", "Unavailable");
            status.put("dbConnected", false);
            return ResponseEntity.status(503).body(ApiResponse.error("Database connectivity check failed"));
        }

        return ResponseEntity.ok(ApiResponse.ok("Service is healthy", status));
    }
}
