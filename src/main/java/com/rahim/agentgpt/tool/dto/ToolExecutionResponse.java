package com.rahim.agentgpt.tool.dto;

import java.util.Map;

public record ToolExecutionResponse(
        boolean success,
        String toolName,
        Map<String, Object> result
) {
}
