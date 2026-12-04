package com.hotelio.booking.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthAndFeatureController {
    
    private final boolean featureXEnabled;
    
    public HealthAndFeatureController(@Value("${feature.x.enabled:false}") boolean featureXEnabled) {
        this.featureXEnabled = featureXEnabled;
    }

    @GetMapping("/ping")
    public String ping() {
        return featureXEnabled ? "pong (Feature X enabled)" : "pong";
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, String>> ready() {
        return ResponseEntity.ok(Map.of("status", "READY"));
    }

    @GetMapping("/feature")
    public ResponseEntity<String> feature() {
        if (featureXEnabled) {
            return ResponseEntity.ok("Feature X is enabled!");
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Feature X is disabled");
    }
}
