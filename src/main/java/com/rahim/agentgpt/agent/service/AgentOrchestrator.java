package com.rahim.agentgpt.agent.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rahim.agentgpt.agent.dto.AgentChatResponse;
import com.rahim.agentgpt.agent.dto.AgentToolCallSummary;
import com.rahim.agentgpt.agent.dto.PendingApprovalSummary;
import com.rahim.agentgpt.agent.exception.MaxToolRoundsExceededException;
import com.rahim.agentgpt.approval.entity.ApprovalRequest;
import com.rahim.agentgpt.approval.service.ApprovalService;
import com.rahim.agentgpt.common.exception.ResourceNotFoundException;
import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.conversation.entity.ChatMessage;
import com.rahim.agentgpt.conversation.entity.Conversation;
import com.rahim.agentgpt.conversation.entity.MessageRole;
import com.rahim.agentgpt.conversation.service.ConversationService;
import com.rahim.agentgpt.execution.entity.ExecutionStatus;
import com.rahim.agentgpt.execution.service.ToolExecutionHistoryService;
import com.rahim.agentgpt.llm.exception.LlmServiceException;
import com.rahim.agentgpt.llm.service.GroqService;
import com.rahim.agentgpt.tool.dto.ToolExecutionResponse;
import com.rahim.agentgpt.tool.exception.ToolExecutionException;
import com.rahim.agentgpt.tool.model.AgentTool;
import com.rahim.agentgpt.tool.registry.ToolRegistry;
import com.rahim.agentgpt.tool.service.ToolExecutionService;
import com.rahim.agentgpt.user.entity.User;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AgentOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(AgentOrchestrator.class);

    private static final String SYSTEM_PROMPT =
            "You are AgentGPT, a helpful autonomous AI assistant. "
                    + "Use the provided tools whenever the user asks to perform an action such as managing tasks, "
                    + "checking weather, searching the web, calculating math, checking dates/times, or drafting/sending emails. "
                    + "For general questions that do not require tools, answer directly and concisely. "
                    + "Always base your final answer on actual tool outputs. "
                    + "If a tool requires human approval, clearly inform the user that approval is pending.";

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final GroqService groqService;
    private final ToolRegistry toolRegistry;
    private final ToolExecutionService toolExecutionService;
    private final ConversationService conversationService;
    private final ToolExecutionHistoryService executionHistoryService;
    private final ApprovalService approvalService;
    private final CurrentUserProvider currentUserProvider;
    private final ObjectMapper objectMapper;
    private final int maxToolRounds;

    public AgentOrchestrator(
            GroqService groqService,
            ToolRegistry toolRegistry,
            ToolExecutionService toolExecutionService,
            ConversationService conversationService,
            ToolExecutionHistoryService executionHistoryService,
            ApprovalService approvalService,
            CurrentUserProvider currentUserProvider,
            ObjectMapper objectMapper,
            @Value("${agent.max-tool-rounds:5}") int maxToolRounds
    ) {
        if (maxToolRounds < 1) {
            throw new IllegalArgumentException("agent.max-tool-rounds must be at least 1");
        }
        this.groqService = groqService;
        this.toolRegistry = toolRegistry;
        this.toolExecutionService = toolExecutionService;
        this.conversationService = conversationService;
        this.executionHistoryService = executionHistoryService;
        this.approvalService = approvalService;
        this.currentUserProvider = currentUserProvider;
        this.objectMapper = objectMapper;
        this.maxToolRounds = maxToolRounds;
    }

    public AgentChatResponse chat(String userMessage) {
        return chat(null, userMessage);
    }

    public AgentChatResponse chat(Long conversationId, String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            throw new IllegalArgumentException("Message must not be blank");
        }

        User user = currentUserProvider.getCurrentUser();
        Conversation conversation = conversationService.getOrCreateConversation(conversationId, userMessage);
        List<ChatMessage> history = conversationService.getRecentContextMessages(conversation.getId());

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        for (ChatMessage past : history) {
            Map<String, Object> msg = toLlmMessage(past);
            if (msg != null) {
                messages.add(msg);
            }
        }

        String trimmedMessage = userMessage.trim();
        conversationService.saveMessage(conversation, MessageRole.USER, trimmedMessage, null, null, null);
        messages.add(Map.of("role", "user", "content", trimmedMessage));

        List<Map<String, Object>> toolDefinitions = toolRegistry.getToolDefinitions();
        List<AgentToolCallSummary> toolCallSummaries = new ArrayList<>();
        List<PendingApprovalSummary> pendingApprovals = new ArrayList<>();

        for (int round = 0; round <= maxToolRounds; round++) {
            JsonNode response = groqService.createChatCompletion(messages, toolDefinitions);
            JsonNode assistantMessage = extractAssistantMessage(response);
            JsonNode toolCallsNode = assistantMessage.get("tool_calls");

            if (toolCallsNode == null || !toolCallsNode.isArray() || toolCallsNode.isEmpty()) {
                String finalContent = extractFinalText(assistantMessage);
                conversationService.saveMessage(conversation, MessageRole.ASSISTANT, finalContent, null, null, null);
                return new AgentChatResponse(
                        true,
                        conversation.getId(),
                        finalContent,
                        List.copyOf(toolCallSummaries),
                        List.copyOf(pendingApprovals)
                );
            }

            if (round == maxToolRounds) {
                throw new MaxToolRoundsExceededException(
                        "Maximum tool execution rounds (" + maxToolRounds + ") exceeded"
                );
            }

            Map<String, Object> assistantToolCallMsg = buildAssistantToolCallMessage(assistantMessage, toolCallsNode);
            messages.add(assistantToolCallMsg);
            conversationService.saveMessage(
                    conversation,
                    MessageRole.ASSISTANT,
                    assistantMessage.path("content").isNull() ? null : assistantMessage.path("content").asText(null),
                    null,
                    null,
                    toJson(toolCallsNode)
            );

            for (JsonNode toolCallNode : toolCallsNode) {
                ToolCallResult callResult = processSingleToolCall(user, conversation, toolCallNode);
                toolCallSummaries.add(callResult.summary());
                if (callResult.pendingApproval() != null) {
                    pendingApprovals.add(callResult.pendingApproval());
                }

                Map<String, Object> toolMessage = new LinkedHashMap<>();
                toolMessage.put("role", "tool");
                toolMessage.put("tool_call_id", callResult.toolCallId());
                toolMessage.put("content", callResult.contentJson());
                messages.add(toolMessage);

                conversationService.saveMessage(
                        conversation,
                        MessageRole.TOOL,
                        callResult.contentJson(),
                        callResult.toolCallId(),
                        callResult.summary().toolName(),
                        null
                );
            }
        }

        throw new MaxToolRoundsExceededException(
                "Maximum tool execution rounds (" + maxToolRounds + ") exceeded"
        );
    }

    private Map<String, Object> toLlmMessage(ChatMessage past) {
        return switch (past.getRole()) {
            case SYSTEM -> Map.of("role", "system", "content", past.getContent() != null ? past.getContent() : "");
            case USER -> Map.of("role", "user", "content", past.getContent() != null ? past.getContent() : "");
            case ASSISTANT -> {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("role", "assistant");
                map.put("content", past.getContent());
                if (past.getToolCallsJson() != null && !past.getToolCallsJson().isBlank()) {
                    try {
                        map.put("tool_calls", objectMapper.readValue(past.getToolCallsJson(), Object.class));
                    } catch (JsonProcessingException ignored) {
                        // Fall back to plain content if stored tool calls are unreadable.
                    }
                }
                yield map;
            }
            case TOOL -> {
                if (past.getToolCallId() == null || past.getToolCallId().isBlank()) {
                    yield null;
                }
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("role", "tool");
                map.put("tool_call_id", past.getToolCallId());
                map.put("content", past.getContent() != null ? past.getContent() : "{}");
                yield map;
            }
        };
    }

    private JsonNode extractAssistantMessage(JsonNode response) {
        if (response == null || !response.has("choices") || response.get("choices").isEmpty()) {
            throw new LlmServiceException("Groq returned an empty response");
        }
        JsonNode message = response.get("choices").get(0).get("message");
        if (message == null || message.isNull()) {
            throw new LlmServiceException("Groq response did not include an assistant message");
        }
        return message;
    }

    private String extractFinalText(JsonNode assistantMessage) {
        JsonNode contentNode = assistantMessage.get("content");
        if (contentNode == null || contentNode.isNull() || contentNode.asText().isBlank()) {
            throw new LlmServiceException("Groq returned an empty assistant message");
        }
        return contentNode.asText();
    }

    private Map<String, Object> buildAssistantToolCallMessage(
            JsonNode assistantMessage,
            JsonNode toolCallsNode
    ) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "assistant");
        JsonNode contentNode = assistantMessage.get("content");
        message.put("content", contentNode != null && !contentNode.isNull() ? contentNode.asText() : null);
        message.put("tool_calls", objectMapper.convertValue(toolCallsNode, Object.class));
        return message;
    }

    private ToolCallResult processSingleToolCall(User user, Conversation conversation, JsonNode toolCallNode) {
        String toolCallId = toolCallNode.path("id").asText("");
        JsonNode functionNode = toolCallNode.path("function");
        String toolName = functionNode.path("name").asText("").trim();
        JsonNode rawArgumentsNode = functionNode.path("arguments");

        if (toolName.isBlank() || !toolRegistry.hasTool(toolName)) {
            log.warn("LLM requested unregistered tool '{}'", toolName);
            String safeName = toolName.isBlank() ? "unknown" : toolName;
            String errJson = toJson(Map.of("error", "Unknown tool: " + safeName));
            executionHistoryService.recordSingle(
                    conversation, user, safeName, rawArgumentsNode.toString(),
                    ExecutionStatus.FAILED, null, "Unknown tool: " + safeName, 0L
            );
            return new ToolCallResult(toolCallId, new AgentToolCallSummary(safeName, "FAILED"), errJson, null);
        }

        Map<String, Object> parsedArguments;
        try {
            parsedArguments = parseArguments(rawArgumentsNode);
        } catch (IllegalArgumentException ex) {
            log.warn("Malformed arguments received for tool '{}'", toolName);
            String errJson = toJson(Map.of("error", ex.getMessage()));
            executionHistoryService.recordSingle(
                    conversation, user, toolName, rawArgumentsNode.toString(),
                    ExecutionStatus.FAILED, null, ex.getMessage(), 0L
            );
            return new ToolCallResult(toolCallId, new AgentToolCallSummary(toolName, "FAILED"), errJson, null);
        }

        AgentTool tool = toolRegistry.getTool(toolName);
        if (tool.requiresApproval(parsedArguments)) {
            String reason = tool.describeApprovalReason(parsedArguments);
            ApprovalRequest approval = approvalService.createPendingApproval(
                    user, conversation, toolName, parsedArguments, reason, toolCallId
            );
            Map<String, Object> approvalPayload = new LinkedHashMap<>();
            approvalPayload.put("status", "REQUIRES_APPROVAL");
            approvalPayload.put("approvalId", approval.getId());
            approvalPayload.put("reason", reason);
            approvalPayload.put("message", "Human approval is required before executing this action.");
            String payload = toJson(approvalPayload);
            return new ToolCallResult(
                    toolCallId,
                    new AgentToolCallSummary(toolName, "REQUIRES_APPROVAL"),
                    payload,
                    new PendingApprovalSummary(approval.getId(), toolName, reason)
            );
        }

        String inputJson = toJson(parsedArguments);
        long startNanos = System.nanoTime();
        try {
            ToolExecutionResponse executionResponse = toolExecutionService.execute(toolName, parsedArguments);
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            String resultJson = toJson(executionResponse.result());
            executionHistoryService.recordSingle(
                    conversation, user, toolName, inputJson,
                    ExecutionStatus.SUCCESS, resultJson, null, durationMs
            );
            return new ToolCallResult(toolCallId, new AgentToolCallSummary(toolName, "SUCCESS"), resultJson, null);
        } catch (IllegalArgumentException | ResourceNotFoundException ex) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            String errJson = toJson(Map.of("error", ex.getMessage()));
            executionHistoryService.recordSingle(
                    conversation, user, toolName, inputJson,
                    ExecutionStatus.FAILED, null, ex.getMessage(), durationMs
            );
            return new ToolCallResult(toolCallId, new AgentToolCallSummary(toolName, "FAILED"), errJson, null);
        } catch (ToolExecutionException ex) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            log.error("Tool '{}' failed during agent orchestration", toolName, ex);
            String errJson = toJson(Map.of("error", "Tool execution failed"));
            executionHistoryService.recordSingle(
                    conversation, user, toolName, inputJson,
                    ExecutionStatus.FAILED, null, "Tool execution failed", durationMs
            );
            return new ToolCallResult(toolCallId, new AgentToolCallSummary(toolName, "FAILED"), errJson, null);
        }
    }

    private Map<String, Object> parseArguments(JsonNode rawArgumentsNode) {
        if (rawArgumentsNode == null || rawArgumentsNode.isMissingNode() || rawArgumentsNode.isNull()) {
            return Map.of();
        }
        if (rawArgumentsNode.isObject()) {
            return objectMapper.convertValue(rawArgumentsNode, MAP_TYPE);
        }
        if (rawArgumentsNode.isTextual()) {
            String json = rawArgumentsNode.asText();
            if (json.isBlank()) {
                return Map.of();
            }
            try {
                JsonNode parsed = objectMapper.readTree(json);
                if (!parsed.isObject()) {
                    throw new IllegalArgumentException("Tool arguments must be a JSON object");
                }
                return objectMapper.convertValue(parsed, MAP_TYPE);
            } catch (JsonProcessingException ex) {
                throw new IllegalArgumentException("Invalid JSON tool arguments");
            }
        }
        throw new IllegalArgumentException("Tool arguments must be a JSON object");
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize tool response payload", ex);
            return "{\"error\":\"Failed to serialize tool response\"}";
        }
    }

    private record ToolCallResult(
            String toolCallId,
            AgentToolCallSummary summary,
            String contentJson,
            PendingApprovalSummary pendingApproval
    ) {
    }
}
