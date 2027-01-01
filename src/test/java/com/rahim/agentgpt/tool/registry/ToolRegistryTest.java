package com.rahim.agentgpt.tool.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.rahim.agentgpt.tool.dto.ToolDescriptor;
import com.rahim.agentgpt.tool.exception.DuplicateToolException;
import com.rahim.agentgpt.tool.exception.ToolNotFoundException;
import com.rahim.agentgpt.tool.model.AgentTool;
import com.rahim.agentgpt.tool.service.ExampleTool;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ToolRegistryTest {

    @Test
    void registersAndRetrievesToolByName() {
        ExampleTool exampleTool = new ExampleTool();
        ToolRegistry registry = new ToolRegistry(List.of(exampleTool));

        assertSame(exampleTool, registry.getTool("example_tool"));
        assertSame(exampleTool, registry.getTool("  example_tool  "));

        List<ToolDescriptor> descriptors = registry.getAvailableTools();
        assertEquals(1, descriptors.size());
        assertEquals("example_tool", descriptors.get(0).name());
        assertEquals(exampleTool.getDescription(), descriptors.get(0).description());
    }

    @Test
    void rejectsDuplicateToolNames() {
        AgentTool first = new StubTool("dup_tool", "First tool");
        AgentTool second = new StubTool("dup_tool", "Second tool");

        assertThrows(DuplicateToolException.class, () -> new ToolRegistry(List.of(first, second)));
    }

    @Test
    void throwsToolNotFoundForUnknownTool() {
        ToolRegistry registry = new ToolRegistry(List.of(new ExampleTool()));

        assertThrows(ToolNotFoundException.class, () -> registry.getTool("missing_tool"));
    }

    @Test
    void throwsIllegalArgumentForBlankToolName() {
        ToolRegistry registry = new ToolRegistry(List.of(new ExampleTool()));

        assertThrows(IllegalArgumentException.class, () -> registry.getTool("   "));
        assertThrows(IllegalArgumentException.class, () -> registry.getTool(null));
    }

    @Test
    void rejectsToolWithBlankNameOnRegistration() {
        AgentTool invalid = new StubTool("  ", "Invalid tool");

        assertThrows(IllegalArgumentException.class, () -> new ToolRegistry(List.of(invalid)));
    }

    private record StubTool(String name, String description) implements AgentTool {
        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getDescription() {
            return description;
        }

        @Override
        public Map<String, Object> execute(Map<String, Object> input) {
            return Map.of();
        }
    }
}
