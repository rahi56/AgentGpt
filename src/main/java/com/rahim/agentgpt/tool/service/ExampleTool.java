package com.rahim.agentgpt.tool.service;

import com.rahim.agentgpt.tool.model.AgentTool;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ExampleTool implements AgentTool {

    private static final String NAME = "example_tool";
    private static final String DESCRIPTION =
            "Accepts a message and returns it with a confirmation to test the AgentGPT tool architecture.";

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return DESCRIPTION;
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        Map<String, Object> messageProperty = new LinkedHashMap<>();
        messageProperty.put("type", "string");
        messageProperty.put("description", "The message to echo back.");

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("message", messageProperty);

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", java.util.List.of("message"));
        return schema;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        Object rawMessage = input.get("message");
        if (!(rawMessage instanceof String message) || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Input field 'message' is required and must be a non-empty string"
            );
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "Tool executed successfully");
        result.put("echo", message.trim());
        return result;
    }
}
