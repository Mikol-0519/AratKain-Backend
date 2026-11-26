package com.aratkain.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Liveness probe.
 *
 * The path stays under {@code /api/auth/} on purpose: three callers depend
 * on it - the web app's warm-up ping, the Android splash ping, and the
 * backend repo's keep-alive GitHub Actions workflow.
 */
@RestController
@RequestMapping("/api/auth")
public class HealthController {

    // GET /api/auth/health
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("AratKain backend is running!");
    }
}
