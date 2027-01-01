package com.rahim.agentgpt.approval.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rahim.agentgpt.approval.dto.ApprovalResponse;
import com.rahim.agentgpt.approval.entity.ApprovalRequest;
import com.rahim.agentgpt.approval.entity.ApprovalStatus;
import com.rahim.agentgpt.approval.repository.ApprovalRequestRepository;
import com.rahim.agentgpt.common.exception.ResourceNotFoundException;
import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.conversation.entity.Conversation;
import com.rahim.agentgpt.conversation.entity.MessageRole;
import com.rahim.agentgpt.conversation.service.ConversationService;
import com.rahim.agentgpt.execution.entity.ExecutionStatus;
import com.rahim.agentgpt.execution.service.ToolExecutionHistoryService;
import com.rahim.agentgpt.tool.dto.ToolExecutionResponse;
import com.rahim.agentgpt.tool.service.ToolExecutionService;
import com.rahim.agentgpt.user.entity.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApprovalService {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ApprovalRequestRepository approvalRepository;
    private final CurrentUserProvider currentUserProvider;
    private final ToolExecutionService toolExecutionService;
    private final ToolExecutionHistoryService executionHistoryService;
    private final ConversationService conversationService;
    private final ObjectMapper objectMapper;
    private final long expirationMinutes;

    public ApprovalService(
            ApprovalRequestRepository approvalRepository,
            CurrentUserProvider currentUserProvider,
            ToolExecutionService toolExecutionService,
            ToolExecutionHistoryService executionHistoryService,
            ConversationService conversationService,
            ObjectMapper objectMapper,
            @Value("${agent.approval-expiration-minutes:60}") long expirationMinutes
    ) {
        this.approvalRepository = approvalRepository;
        this.currentUserProvider = currentUserProvider;
        this.toolExecutionService = toolExecutionService;
        this.executionHistoryService = executionHistoryService;
        this.conversationService = conversationService;
        this.objectMapper = objectMapper;
        this.expirationMinutes = Math.max(1, expirationMinutes);
    }

    @Transactional
    public ApprovalRequest createPendingApproval(
            User user,
            Conversation conversation,
            String toolName,
            Map<String, Object> input,
            String reason,
            String toolCallId
    ) {
        String inputJson = toJson(input);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(expirationMinutes);
        ApprovalRequest request = new ApprovalRequest(
                user, conversation, toolName, inputJson, reason, toolCallId, expiresAt
        );
        ApprovalRequest saved = approvalRepository.save(request);
        executionHistoryService.recordSingle(
                conversation,
                user,
                toolName,
                inputJson,
                ExecutionStatus.REQUIRES_APPROVAL,
                null,
                "Awaiting user approval (#" + saved.getId() + ")",
                0L
        );
        return saved;
    }

    @Transactional
    public List<ApprovalResponse> listPendingApprovals() {
        Long userId = currentUserProvider.getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        List<ApprovalRequest> pending = approvalRepository.findByUserIdAndStatusOrderByCreatedAtDesc(
                userId, ApprovalStatus.PENDING
        );
        return pending.stream()
                .filter(request -> {
                    if (request.isExpired(now)) {
                        request.setStatus(ApprovalStatus.EXPIRED);
                        request.setDecidedAt(now);
                        approvalRepository.save(request);
                        return false;
                    }
                    return true;
                })
                .map(ApprovalResponse::from)
                .toList();
    }

    @Transactional
    public ApprovalResponse approve(Long id, String note) {
        ApprovalRequest request = getOwnedPendingRequest(id);
        Map<String, Object> args = parseArguments(request.getInputArgumentsJson());
        User user = currentUserProvider.getCurrentUser();
        long startNanos = System.nanoTime();

        try {
            ToolExecutionResponse execution = toolExecutionService.execute(request.getToolName(), args);
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            String resultJson = toJson(execution.result());

            request.setStatus(ApprovalStatus.APPROVED);
            request.setExecutionResultJson(resultJson);
            request.setDecisionNote(note);
            request.setDecidedAt(LocalDateTime.now());
            approvalRepository.save(request);

            executionHistoryService.recordSingle(
                    request.getConversation(),
                    user,
                    request.getToolName(),
                    request.getInputArgumentsJson(),
                    ExecutionStatus.SUCCESS,
                    resultJson,
                    null,
                    durationMs
            );

            if (request.getConversation() != null) {
                conversationService.saveMessage(
                        request.getConversation(),
                        MessageRole.ASSISTANT,
                        "Approved and executed " + request.getToolName() + " successfully.",
                        null,
                        request.getToolName(),
                        null
                );
            }
            return ApprovalResponse.from(request);
        } catch (Exception ex) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            request.setStatus(ApprovalStatus.FAILED);
            request.setDecisionNote(note);
            request.setDecidedAt(LocalDateTime.now());
            request.setExecutionResultJson(toJson(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Execution failed")));
            approvalRepository.save(request);

            executionHistoryService.recordSingle(
                    request.getConversation(),
                    user,
                    request.getToolName(),
                    request.getInputArgumentsJson(),
                    ExecutionStatus.FAILED,
                    null,
                    ex.getMessage(),
                    durationMs
            );
            return ApprovalResponse.from(request);
        }
    }

    @Transactional
    public ApprovalResponse reject(Long id, String note) {
        ApprovalRequest request = getOwnedPendingRequest(id);
        User user = currentUserProvider.getCurrentUser();

        request.setStatus(ApprovalStatus.REJECTED);
        request.setDecisionNote(note);
        request.setDecidedAt(LocalDateTime.now());
        approvalRepository.save(request);

        executionHistoryService.recordSingle(
                request.getConversation(),
                user,
                request.getToolName(),
                request.getInputArgumentsJson(),
                ExecutionStatus.REJECTED,
                null,
                note != null && !note.isBlank() ? note : "Rejected by user",
                0L
        );

        if (request.getConversation() != null) {
            conversationService.saveMessage(
                    request.getConversation(),
                    MessageRole.ASSISTANT,
                    "Action " + request.getToolName() + " was rejected by user.",
                    null,
                    request.getToolName(),
                    null
            );
        }
        return ApprovalResponse.from(request);
    }

    private ApprovalRequest getOwnedPendingRequest(Long id) {
        Long userId = currentUserProvider.getCurrentUserId();
        ApprovalRequest request = approvalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found with id: " + id));

        if (request.isExpired(LocalDateTime.now())) {
            request.setStatus(ApprovalStatus.EXPIRED);
            request.setDecidedAt(LocalDateTime.now());
            approvalRepository.save(request);
            throw new IllegalArgumentException("Approval request has expired");
        }
        if (request.getStatus() != ApprovalStatus.PENDING) {
            throw new IllegalArgumentException("Approval request has already been processed (" + request.getStatus() + ")");
        }
        return request;
    }

    private Map<String, Object> parseArguments(String json) {
        try {
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Stored approval arguments are invalid JSON");
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize approval payload", ex);
        }
    }
}
