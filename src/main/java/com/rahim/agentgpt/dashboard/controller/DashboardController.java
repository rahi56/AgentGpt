package com.rahim.agentgpt.dashboard.controller;

import com.rahim.agentgpt.approval.entity.ApprovalStatus;
import com.rahim.agentgpt.approval.repository.ApprovalRequestRepository;
import com.rahim.agentgpt.common.response.ApiResponse;
import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.conversation.repository.ConversationRepository;
import com.rahim.agentgpt.dashboard.dto.DashboardSummaryResponse;
import com.rahim.agentgpt.execution.dto.ToolExecutionHistoryResponse;
import com.rahim.agentgpt.execution.repository.ToolExecutionRepository;
import com.rahim.agentgpt.task.entity.TaskStatus;
import com.rahim.agentgpt.task.repository.TaskRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final CurrentUserProvider currentUserProvider;
    private final ConversationRepository conversationRepository;
    private final TaskRepository taskRepository;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final ToolExecutionRepository toolExecutionRepository;

    public DashboardController(
            CurrentUserProvider currentUserProvider,
            ConversationRepository conversationRepository,
            TaskRepository taskRepository,
            ApprovalRequestRepository approvalRequestRepository,
            ToolExecutionRepository toolExecutionRepository
    ) {
        this.currentUserProvider = currentUserProvider;
        this.conversationRepository = conversationRepository;
        this.taskRepository = taskRepository;
        this.approvalRequestRepository = approvalRequestRepository;
        this.toolExecutionRepository = toolExecutionRepository;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> summary() {
        Long userId = currentUserProvider.getCurrentUserId();
        long conversations = conversationRepository.countByUserId(userId);
        long totalTasks = taskRepository.countByUserId(userId);
        long completedTasks = taskRepository.countByUserIdAndStatus(userId, TaskStatus.COMPLETED);
        long pendingTasks = taskRepository.countByUserIdAndStatus(userId, TaskStatus.PENDING);
        long pendingApprovals = approvalRequestRepository.countByUserIdAndStatusAndExpiresAtAfter(
                userId, ApprovalStatus.PENDING, LocalDateTime.now()
        );
        long totalExecutions = toolExecutionRepository.countByUserId(userId);
        List<ToolExecutionHistoryResponse> recent = toolExecutionRepository
                .findByUserIdOrderByStartedAtDesc(userId, PageRequest.of(0, 5))
                .getContent().stream()
                .map(ToolExecutionHistoryResponse::from)
                .toList();

        DashboardSummaryResponse response = new DashboardSummaryResponse(
                conversations, totalTasks, completedTasks, pendingTasks, pendingApprovals, totalExecutions, recent
        );
        return ResponseEntity.ok(ApiResponse.ok("Dashboard summary retrieved", response));
    }
}
