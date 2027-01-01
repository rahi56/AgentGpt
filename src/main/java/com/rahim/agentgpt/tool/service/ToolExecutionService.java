package com.rahim.agentgpt.tool.service;

import com.rahim.agentgpt.common.exception.ResourceNotFoundException;
import com.rahim.agentgpt.tool.dto.ToolDescriptor;
import com.rahim.agentgpt.tool.dto.ToolExecutionResponse;
import com.rahim.agentgpt.tool.exception.ToolExecutionException;
import com.rahim.agentgpt.tool.model.AgentTool;
import com.rahim.agentgpt.tool.registry.ToolRegistry;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ToolExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ToolExecutionService.class);

    private final ToolRegistry toolRegistry;

    public ToolExecutionService(ToolRegistry toolRegistry) {
        this.toolRegistry = toolRegistry;
    }

    public List<ToolDescriptor> listAvailableTools() {
        return toolRegistry.getAvailableTools();
    }

    public ToolExecutionResponse execute(String toolName, Map<String, Object> input) {
        AgentTool tool = toolRegistry.getTool(toolName);
        Map<String, Object> safeInput = input != null ? input : Map.of();

        try {
            Map<String, Object> result = tool.execute(safeInput);
            return new ToolExecutionResponse(true, tool.getName(), result != null ? result : Map.of());
        } catch (IllegalArgumentException | ResourceNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Error executing tool '{}'", tool.getName(), ex);
            throw new ToolExecutionException("Failed to execute tool: " + tool.getName(), ex);
        }
    }
}
