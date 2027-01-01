package com.rahim.agentgpt.agent.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rahim.agentgpt.agent.dto.AgentChatResponse;
import com.rahim.agentgpt.agent.exception.MaxToolRoundsExceededException;
import com.rahim.agentgpt.approval.entity.ApprovalRequest;
import com.rahim.agentgpt.approval.service.ApprovalService;
import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.conversation.entity.Conversation;
import com.rahim.agentgpt.conversation.service.ConversationService;
import com.rahim.agentgpt.execution.service.ToolExecutionHistoryService;
import com.rahim.agentgpt.llm.service.GroqService;
import com.rahim.agentgpt.task.dto.TaskResponse;
import com.rahim.agentgpt.task.entity.TaskStatus;
import com.rahim.agentgpt.task.service.TaskService;
import com.rahim.agentgpt.task.service.TaskTool;
import com.rahim.agentgpt.tool.builtin.EmailTool;
import com.rahim.agentgpt.tool.registry.ToolRegistry;
import com.rahim.agentgpt.tool.service.ExampleTool;
import com.rahim.agentgpt.tool.service.ToolExecutionService;
import com.rahim.agentgpt.user.entity.Role;
import com.rahim.agentgpt.user.entity.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AgentOrchestratorTest {

    @Mock
    private GroqService groqService;

    @Mock
    private TaskService taskService;

    @Mock
    private ConversationService conversationService;

    @Mock
    private ToolExecutionHistoryService executionHistoryService;

    @Mock
    private ApprovalService approvalService;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private ObjectMapper objectMapper;
    private ToolRegistry toolRegistry;
    private AgentOrchestrator orchestrator;
    private User user;
    private Conversation conversation;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        user = new User("Rahim", "rahim@example.com", "hash", Role.USER);
        user.setId(1L);
        conversation = new Conversation(user, "Test Conversation");
        conversation.setId(10L);

        lenient().when(currentUserProvider.getCurrentUser()).thenReturn(user);
        lenient().when(conversationService.getOrCreateConversation(any(), any())).thenReturn(conversation);
        lenient().when(conversationService.getRecentContextMessages(anyLong())).thenReturn(List.of());

        TaskTool taskTool = new TaskTool(taskService);
        ExampleTool exampleTool = new ExampleTool();
        EmailTool emailTool = new EmailTool(null, "", "");
        toolRegistry = new ToolRegistry(List.of(taskTool, exampleTool, emailTool));
        ToolExecutionService toolExecutionService = new ToolExecutionService(toolRegistry);

        orchestrator = new AgentOrchestrator(
                groqService,
                toolRegistry,
                toolExecutionService,
                conversationService,
                executionHistoryService,
                approvalService,
                currentUserProvider,
                objectMapper,
                3
        );
    }

    @Test
    void returnsNormalResponseWithoutToolCalls() throws Exception {
        JsonNode groqResponse = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": "Spring Boot is a Java framework."
                    }
                  }]
                }
                """);
        when(groqService.createChatCompletion(anyList(), anyList())).thenReturn(groqResponse);

        AgentChatResponse response = orchestrator.chat("Explain what Spring Boot is.");

        assertTrue(response.success());
        assertEquals(10L, response.conversationId());
        assertEquals("Spring Boot is a Java framework.", response.message());
        assertTrue(response.toolCalls().isEmpty());
        verify(groqService, times(1)).createChatCompletion(anyList(), anyList());
    }

    @Test
    void executesTaskToolCreateAndForwardsResultToGroq() throws Exception {
        TaskResponse created = new TaskResponse(
                1L, "Learn Docker", null, TaskStatus.PENDING, LocalDateTime.now(), LocalDateTime.now()
        );
        when(taskService.createTask(any())).thenReturn(created);

        JsonNode toolCallResponse = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": null,
                      "tool_calls": [{
                        "id": "call_create_1",
                        "type": "function",
                        "function": {
                          "name": "task_management",
                          "arguments": "{\\"operation\\":\\"CREATE\\",\\"title\\":\\"Learn Docker\\"}"
                        }
                      }]
                    }
                  }]
                }
                """);
        JsonNode finalResponse = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": "I have created the task 'Learn Docker'."
                    }
                  }]
                }
                """);
        when(groqService.createChatCompletion(anyList(), anyList()))
                .thenReturn(toolCallResponse)
                .thenReturn(finalResponse);

        AgentChatResponse response = orchestrator.chat("Create a task to learn Docker tomorrow.");

        assertTrue(response.success());
        assertEquals(1, response.toolCalls().size());
        assertEquals("SUCCESS", response.toolCalls().get(0).status());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Map<String, Object>>> messagesCaptor = ArgumentCaptor.forClass(List.class);
        verify(groqService, times(2)).createChatCompletion(messagesCaptor.capture(), anyList());
        List<Map<String, Object>> secondCallMessages = messagesCaptor.getAllValues().get(1);
        Map<String, Object> toolMessage = secondCallMessages.get(secondCallMessages.size() - 1);
        assertEquals("tool", toolMessage.get("role"));
        assertEquals("call_create_1", toolMessage.get("tool_call_id"));
    }

    @Test
    void routesEmailSendToApprovalInsteadOfExecutingDirectly() throws Exception {
        ApprovalRequest pending = new ApprovalRequest(
                user, conversation, "email_tool", "{}", "Send email to a@b.com", "call_mail",
                LocalDateTime.now().plusHours(1)
        );
        when(approvalService.createPendingApproval(eq(user), eq(conversation), eq("email_tool"), any(), any(), eq("call_mail")))
                .thenReturn(pending);

        JsonNode mailToolCall = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": null,
                      "tool_calls": [{
                        "id": "call_mail",
                        "type": "function",
                        "function": {
                          "name": "email_tool",
                          "arguments": "{\\"operation\\":\\"SEND\\",\\"to\\":\\"a@b.com\\",\\"subject\\":\\"Hi\\",\\"body\\":\\"Hello\\"}"
                        }
                      }]
                    }
                  }]
                }
                """);
        JsonNode finalResponse = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": "This email requires your approval before sending."
                    }
                  }]
                }
                """);
        when(groqService.createChatCompletion(anyList(), anyList()))
                .thenReturn(mailToolCall)
                .thenReturn(finalResponse);

        AgentChatResponse response = orchestrator.chat("Send an email to a@b.com saying Hello.");

        assertTrue(response.success());
        assertEquals("REQUIRES_APPROVAL", response.toolCalls().get(0).status());
        assertEquals(1, response.pendingApprovals().size());
        verify(approvalService).createPendingApproval(eq(user), eq(conversation), eq("email_tool"), any(), any(), eq("call_mail"));
    }

    @Test
    void handlesUnknownToolAndMalformedArgumentsSafely() throws Exception {
        JsonNode response1 = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": null,
                      "tool_calls": [
                        {
                          "id": "call_unknown",
                          "type": "function",
                          "function": { "name": "missing_tool", "arguments": "{}" }
                        },
                        {
                          "id": "call_bad",
                          "type": "function",
                          "function": { "name": "task_management", "arguments": "{invalid" }
                        }
                      ]
                    }
                  }]
                }
                """);
        JsonNode response2 = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": { "role": "assistant", "content": "Could not execute those calls." }
                  }]
                }
                """);
        when(groqService.createChatCompletion(anyList(), anyList()))
                .thenReturn(response1)
                .thenReturn(response2);

        AgentChatResponse result = orchestrator.chat("Run bad calls");

        assertEquals(2, result.toolCalls().size());
        assertEquals("FAILED", result.toolCalls().get(0).status());
        assertEquals("FAILED", result.toolCalls().get(1).status());
        verify(taskService, never()).createTask(any());
    }

    @Test
    void enforcesMaxToolRoundsLimit() throws Exception {
        when(taskService.getAllTasks()).thenReturn(List.of());
        JsonNode endlessToolCall = objectMapper.readTree("""
                {
                  "choices": [{
                    "message": {
                      "role": "assistant",
                      "content": null,
                      "tool_calls": [{
                        "id": "call_loop",
                        "type": "function",
                        "function": { "name": "task_management", "arguments": "{\\"operation\\":\\"LIST\\"}" }
                      }]
                    }
                  }]
                }
                """);
        when(groqService.createChatCompletion(anyList(), anyList())).thenReturn(endlessToolCall);

        assertThrows(MaxToolRoundsExceededException.class, () -> orchestrator.chat("Loop"));
        verify(groqService, times(4)).createChatCompletion(anyList(), eq(toolRegistry.getToolDefinitions()));
    }
}
