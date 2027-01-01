package com.rahim.agentgpt.execution.service;

import com.rahim.agentgpt.common.exception.ResourceNotFoundException;
import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.conversation.entity.Conversation;
import com.rahim.agentgpt.execution.dto.ToolExecutionHistoryResponse;
import com.rahim.agentgpt.execution.entity.ExecutionStatus;
import com.rahim.agentgpt.execution.entity.ToolExecution;
import com.rahim.agentgpt.execution.repository.ToolExecutionRepository;
import com.rahim.agentgpt.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ToolExecutionHistoryService {

    private final ToolExecutionRepository executionRepository;
    private final CurrentUserProvider currentUserProvider;

    public ToolExecutionHistoryService(
            ToolExecutionRepository executionRepository,
            CurrentUserProvider currentUserProvider
    ) {
        this.executionRepository = executionRepository;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public ToolExecution recordStart(Conversation conversation, User user, String toolName, String inputJson) {
        ToolExecution execution = new ToolExecution(conversation, user, toolName, inputJson, ExecutionStatus.PENDING);
        return executionRepository.save(execution);
    }

    @Transactional
    public ToolExecution recordSingle(
            Conversation conversation,
            User user,
            String toolName,
            String inputJson,
            ExecutionStatus status,
            String outputJson,
            String errorMessage,
            long durationMs
    ) {
        ToolExecution execution = new ToolExecution(conversation, user, toolName, inputJson, status);
        execution.markCompleted(status, outputJson, errorMessage, durationMs);
        return executionRepository.save(execution);
    }

    @Transactional
    public ToolExecution complete(
            ToolExecution execution,
            ExecutionStatus status,
            String outputJson,
            String errorMessage,
            long durationMs
    ) {
        execution.markCompleted(status, outputJson, errorMessage, durationMs);
        return executionRepository.save(execution);
    }

    @Transactional(readOnly = true)
    public Page<ToolExecutionHistoryResponse> listExecutions(Pageable pageable) {
        Long userId = currentUserProvider.getCurrentUserId();
        return executionRepository.findByUserIdOrderByStartedAtDesc(userId, pageable)
                .map(ToolExecutionHistoryResponse::from);
    }

    @Transactional(readOnly = true)
    public ToolExecutionHistoryResponse getExecution(Long id) {
        Long userId = currentUserProvider.getCurrentUserId();
        ToolExecution execution = executionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Execution not found with id: " + id));
        return ToolExecutionHistoryResponse.from(execution);
    }
}
