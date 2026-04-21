package com.example.MehdiDemoApplication.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RootController {

    private static final Logger log = LoggerFactory.getLogger(RootController.class);

    @GetMapping("/")
    public Map<String, String> home() {
        log.debug("Root endpoint called");
        return Map.of(
                "app", "Mehdi AI Generator API",
                "status", "running",
                "frontend", "Open http://localhost:3000 for UI",
                "docs_hint", "Use /api/public/plans and /api/public/options to test API"
        );
    }
}
