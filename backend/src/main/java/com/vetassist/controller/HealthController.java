package com.vetassist.controller;

import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    private final JdbcTemplate jdbc;
    private final ApplicationAvailability availability;
    public HealthController(JdbcTemplate jdbc, ApplicationAvailability availability) {
        this.jdbc = jdbc;
        this.availability = availability;
    }
    @GetMapping
    public ResponseEntity<Map<String, Object>> health() { return readiness(); }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> readiness() {
        if (availability.getReadinessState() != ReadinessState.ACCEPTING_TRAFFIC) {
            return ResponseEntity.status(503).body(Map.of("status", "STARTING"));
        }
        try {
            jdbc.query(connection -> {
                var statement = connection.prepareStatement("select 1");
                statement.setQueryTimeout(2);
                return statement;
            }, rs -> { if (rs.next()) return rs.getInt(1); return 0; });
            return ResponseEntity.ok(Map.of("status", "UP", "database", "UP", "timestamp", Instant.now()));
        } catch (DataAccessException unavailable) {
            return ResponseEntity.status(503).body(Map.of("status", "UNAVAILABLE"));
        }
    }
}
