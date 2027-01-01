package com.rahim.agentgpt.tool.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rahim.agentgpt.tool.dto.ToolExecutionResponse;
import com.rahim.agentgpt.tool.exception.ToolExecutionException;
import com.rahim.agentgpt.tool.exception.ToolNotFoundException;
import com.rahim.agentgpt.tool.model.AgentTool;
import com.rahim.agentgpt.tool.registry.ToolRegistry;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ToolExecutionServiceTest {

    @Test
    void executesExampleToolSuccessfully() {
        ToolRegistry registry = new ToolRegistry(List.of(new ExampleTool()));
        ToolExecutionService service = new ToolExecutionService(registry);

        ToolExecutionResponse response = service.execute(
                "example_tool",
                Map.of("message", "Hello AgentGPT")
        );

        assertTrue(response.success());
        assertEquals("example_tool", response.toolName());
        assertEquals("Tool executed successfully", response.result().get("message"));
        assertEquals("Hello AgentGPT", response.result().get("echo"));
    }

    @Test
    void throwsToolNotFoundForUnknownTool() {
        ToolRegistry registry = new ToolRegistry(List.of(new ExampleTool()));
        ToolExecutionService service = new ToolExecutionService(registry);

        assertThrows(ToolNotFoundException.class, () -> service.execute("unknown_tool", Map.of()));
    }

    @Test
    void propagatesIllegalArgumentForInvalidInput() {
        ToolRegistry registry = new ToolRegistry(List.of(new ExampleTool()));
        ToolExecutionService service = new ToolExecutionService(registry);

        assertThrows(IllegalArgumentException.class, () -> service.execute("example_tool", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> service.execute("example_tool", null));
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute("example_tool", Map.of("message", "   "))
        );
    }

    @Test
    void wrapsUnexpectedToolFailureWithoutLeakingDetails() {
        AgentTool failingTool = new AgentTool() {
            @Override
            public String getName() {
                return "failing_tool";
            }

            @Override
            public String getDescription() {
                return "Always fails";
            }

            @Override
            public Map<String, Object> execute(Map<String, Object> input) {
                throw new RuntimeException("sensitive internal secret error");
            }
        };

        ToolRegistry registry = new ToolRegistry(List.of(failingTool));
        ToolExecutionService service = new ToolExecutionService(registry);

        ToolExecutionException ex = assertThrows(
                ToolExecutionException.class,
                () -> service.execute("failing_tool", Map.of())
        );
        assertEquals("Failed to execute tool: failing_tool", ex.getMessage());
        assertFalse(ex.getMessage().contains("sensitive"));
    }
}
