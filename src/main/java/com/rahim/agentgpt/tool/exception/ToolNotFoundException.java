package com.rahim.agentgpt.tool.exception;

import com.rahim.agentgpt.common.exception.ResourceNotFoundException;

public class ToolNotFoundException extends ResourceNotFoundException {

    public ToolNotFoundException(String toolName) {
        super("Tool not found: " + toolName);
    }
}
