package com.rahim.agentgpt.tool.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.rahim.agentgpt.common.security.JwtService;
import com.rahim.agentgpt.tool.registry.ToolRegistry;
import com.rahim.agentgpt.tool.service.ExampleTool;
import com.rahim.agentgpt.tool.service.ToolExecutionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ToolController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({ToolRegistry.class, ToolExecutionService.class, ExampleTool.class})
class ToolControllerTest {

    @MockitoBean
    private JwtService jwtService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsAutomaticallyRegisteredExampleTool() throws Exception {
        mockMvc.perform(get("/api/tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].name").value("example_tool"))
                .andExpect(jsonPath("$.data[0].description").exists());
    }

    @Test
    void executesExampleTool() throws Exception {
        String body = """
                {
                  "toolName": "example_tool",
                  "input": {
                    "message": "Hello AgentGPT"
                  }
                }
                """;

        mockMvc.perform(post("/api/tools/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.toolName").value("example_tool"))
                .andExpect(jsonPath("$.result.message").value("Tool executed successfully"))
                .andExpect(jsonPath("$.result.echo").value("Hello AgentGPT"));
    }

    @Test
    void returnsNotFoundForUnknownTool() throws Exception {
        String body = """
                {
                  "toolName": "does_not_exist",
                  "input": {}
                }
                """;

        mockMvc.perform(post("/api/tools/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Tool not found: does_not_exist"));
    }

    @Test
    void returnsBadRequestForMissingToolName() throws Exception {
        String body = """
                {
                  "toolName": "",
                  "input": {}
                }
                """;

        mockMvc.perform(post("/api/tools/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.toolName").value("Tool name is required"));
    }

    @Test
    void returnsBadRequestForInvalidToolInput() throws Exception {
        String body = """
                {
                  "toolName": "example_tool",
                  "input": {}
                }
                """;

        mockMvc.perform(post("/api/tools/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}
