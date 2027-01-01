package com.rahim.agentgpt.approval.dto;

import com.rahim.agentgpt.approval.entity.ApprovalRequest;
import com.rahim.agentgpt.approval.entity.ApprovalStatus;
import java.time.LocalDateTime;

public record ApprovalResponse(
        Long id,
        Long conversationId,
        String toolName,
        String inputArgumentsJson,
        String reason,
        ApprovalStatus status,
        String executionResultJson,
        String decisionNote,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        LocalDateTime decidedAt
) {
    public static ApprovalResponse from(ApprovalRequest request) {
        return new ApprovalResponse(
                request.getId(),
                request.getConversation() != null ? request.getConversation().getId() : null,
                request.getToolName(),
                request.getInputArgumentsJson(),
                request.getReason(),
                request.getStatus(),
                request.getExecutionResultJson(),
                request.getDecisionNote(),
                request.getCreatedAt(),
                request.getExpiresAt(),
                request.getDecidedAt()
        );
    }
}
