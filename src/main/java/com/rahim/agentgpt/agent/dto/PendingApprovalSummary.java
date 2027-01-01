package com.rahim.agentgpt.agent.dto;

public record PendingApprovalSummary(
        Long id,
        String toolName,
        String reason
) {
}
