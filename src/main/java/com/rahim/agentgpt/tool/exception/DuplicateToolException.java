package com.rahim.agentgpt.tool.exception;

public class DuplicateToolException extends IllegalStateException {

    public DuplicateToolException(String toolName) {
        super("Duplicate tool name registered: " + toolName);
    }
}
