package com.rahim.agentgpt.health.controller;

import com.rahim.agentgpt.common.response.ApiResponse;
import com.rahim.agentgpt.health.dto.HealthStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final String applicationName;

    public HealthController(@Value("${spring.application.name:AgentGPT}") String applicationName) {
        this.applicationName = applicationName;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthStatusResponse>> checkHealth() {
        HealthStatusResponse status = new HealthStatusResponse(applicationName, "UP");
        return ResponseEntity.ok(ApiResponse.ok("AgentGPT backend is running", status));
    }
}
