package com.rahim.agentgpt.tool.registry;

import com.rahim.agentgpt.tool.dto.ToolDescriptor;
import com.rahim.agentgpt.tool.exception.DuplicateToolException;
import com.rahim.agentgpt.tool.exception.ToolNotFoundException;
import com.rahim.agentgpt.tool.model.AgentTool;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ToolRegistry {

    private final Map<String, AgentTool> toolsByName;

    public ToolRegistry(List<AgentTool> tools) {
        Map<String, AgentTool> registered = new LinkedHashMap<>();
        if (tools != null) {
            for (AgentTool tool : tools) {
                String name = normalizeAndValidateName(tool);
                if (registered.containsKey(name)) {
                    throw new DuplicateToolException(name);
                }
                registered.put(name, tool);
            }
        }
        this.toolsByName = Collections.unmodifiableMap(registered);
    }

    public AgentTool getTool(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tool name must not be blank");
        }
        String normalized = name.trim();
        AgentTool tool = toolsByName.get(normalized);
        if (tool == null) {
            throw new ToolNotFoundException(normalized);
        }
        return tool;
    }

    public List<ToolDescriptor> getAvailableTools() {
        return toolsByName.values().stream()
                .map(tool -> new ToolDescriptor(tool.getName(), tool.getDescription()))
                .toList();
    }

    public boolean hasTool(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        return toolsByName.containsKey(name.trim());
    }

    /**
     * Returns OpenAI/Groq-compatible tool definitions for function calling.
     */
    public List<Map<String, Object>> getToolDefinitions() {
        return toolsByName.values().stream()
                .map(this::toOpenAiToolDefinition)
                .toList();
    }

    private Map<String, Object> toOpenAiToolDefinition(AgentTool tool) {
        Map<String, Object> function = new LinkedHashMap<>();
        function.put("name", tool.getName());
        function.put("description", tool.getDescription());
        function.put("parameters", tool.getParametersSchema());

        Map<String, Object> definition = new LinkedHashMap<>();
        definition.put("type", "function");
        definition.put("function", function);
        return definition;
    }

    private String normalizeAndValidateName(AgentTool tool) {
        if (tool == null || tool.getName() == null || tool.getName().isBlank()) {
            throw new IllegalArgumentException("Registered tool must have a non-blank name");
        }
        return tool.getName().trim();
    }
}
