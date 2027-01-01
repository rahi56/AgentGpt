package com.rahim.agentgpt.agent.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rahim.agentgpt.agent.dto.AgentChatResponse;
import com.rahim.agentgpt.agent.dto.AgentToolCallSummary;
import com.rahim.agentgpt.agent.service.AgentOrchestrator;
import com.rahim.agentgpt.common.security.JwtService;
import com.rahim.agentgpt.llm.exception.LlmServiceException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AgentController.class)
@AutoConfigureMockMvc(addFilters = false)
class AgentControllerTest {

    @MockitoBean
    private JwtService jwtService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgentOrchestrator agentOrchestrator;

    @Test
    void returnsAgentResponseWithToolCalls() throws Exception {
        AgentChatResponse response = new AgentChatResponse(
                true,
                "Your task has been created successfully.",
                List.of(new AgentToolCallSummary("task_management", "SUCCESS"))
        );
        when(agentOrchestrator.chat(null, "Create a task to learn Docker tomorrow.")).thenReturn(response);

        mockMvc.perform(post("/api/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Create a task to learn Docker tomorrow."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Your task has been created successfully."))
                .andExpect(jsonPath("$.toolCalls[0].toolName").value("task_management"))
                .andExpect(jsonPath("$.toolCalls[0].status").value("SUCCESS"));
    }

    @Test
    void rejectsBlankMessage() throws Exception {
        mockMvc.perform(post("/api/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "   "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.message").value("Message is required"));
    }

    @Test
    void returnsBadGatewayWhenLlmFails() throws Exception {
        when(agentOrchestrator.chat(null, "Hi")).thenThrow(new LlmServiceException("Groq returned an empty response"));

        mockMvc.perform(post("/api/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Hi"
                                }
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Groq returned an empty response"));
    }
}
