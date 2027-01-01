package com.rahim.agentgpt.agent.dto;

import java.util.List;

public record AgentChatResponse(
        boolean success,
        Long conversationId,
        String message,
        List<AgentToolCallSummary> toolCalls,
        List<PendingApprovalSummary> pendingApprovals
) {
    public AgentChatResponse(boolean success, String message, List<AgentToolCallSummary> toolCalls) {
        this(success, null, message, toolCalls, List.of());
    }
}
