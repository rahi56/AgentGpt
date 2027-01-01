package com.rahim.agentgpt.execution.dto;

import com.rahim.agentgpt.execution.entity.ExecutionStatus;
import com.rahim.agentgpt.execution.entity.ToolExecution;
import java.time.LocalDateTime;

public record ToolExecutionHistoryResponse(
        Long id,
        Long conversationId,
        String toolName,
        String inputParameters,
        String outputResult,
        ExecutionStatus status,
        String errorMessage,
        Long durationMs,
        LocalDateTime startedAt,
        LocalDateTime completedAt
) {
    public static ToolExecutionHistoryResponse from(ToolExecution execution) {
        return new ToolExecutionHistoryResponse(
                execution.getId(),
                execution.getConversation() != null ? execution.getConversation().getId() : null,
                execution.getToolName(),
                execution.getInputParameters(),
                execution.getOutputResult(),
                execution.getStatus(),
                execution.getErrorMessage(),
                execution.getDurationMs(),
                execution.getStartedAt(),
                execution.getCompletedAt()
        );
    }
}
