
package com.webintentos.controller;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> checkHealth() {

        try (Connection connection = dataSource.getConnection()) {

            if (connection.isValid(2)) {
                return ResponseEntity.ok(
                    Map.of(
                        "application", "WebIntentOS",
                        "status", "UP",
                        "database", "UP"
                    )
                );
            }

        } catch (SQLException exception) {

            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                    Map.of(
                        "application", "WebIntentOS",
                        "status", "DOWN",
                        "database", "DOWN"
                    )
                );
        }

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(
                Map.of(
                    "application", "WebIntentOS",
                    "status", "DOWN",
                    "database", "DOWN"
                )
            );
    }
}
