package com.rahim.agentgpt.dashboard.dto;

import com.rahim.agentgpt.execution.dto.ToolExecutionHistoryResponse;
import java.util.List;

public record DashboardSummaryResponse(
        long totalConversations,
        long totalTasks,
        long completedTasks,
        long pendingTasks,
        long pendingApprovals,
        long totalExecutions,
        List<ToolExecutionHistoryResponse> recentExecutions
) {
}
