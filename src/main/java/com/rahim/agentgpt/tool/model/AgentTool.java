package com.rahim.agentgpt.tool.model;

import java.util.Map;

/**
 * Contract for all executable tools that can be registered and invoked by AgentGPT.
 */
public interface AgentTool {

    String getName();

    String getDescription();

    Map<String, Object> execute(Map<String, Object> input);

    /**
     * JSON Schema describing the accepted input parameters for LLM tool calling.
     */
    default Map<String, Object> getParametersSchema() {
        return Map.of(
                "type", "object",
                "properties", Map.of()
        );
    }

    /**
     * Returns true if invoking this tool with the given arguments requires explicit human approval.
     */
    default boolean requiresApproval(Map<String, Object> input) {
        return false;
    }

    /**
     * Human-readable reason shown in the approval prompt when {@link #requiresApproval(Map)} returns true.
     */
    default String describeApprovalReason(Map<String, Object> input) {
        return "This action requires your approval before execution.";
    }
}
