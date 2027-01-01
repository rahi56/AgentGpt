package com.rahim.agentgpt.tool.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record ToolExecutionRequest(
        @NotBlank(message = "Tool name is required")
        String toolName,
        Map<String, Object> input
) {
}
