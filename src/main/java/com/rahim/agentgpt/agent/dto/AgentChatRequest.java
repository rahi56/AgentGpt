package com.rahim.agentgpt.agent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentChatRequest(
        Long conversationId,

        @NotBlank(message = "Message is required")
        @Size(max = 4000, message = "Message must not exceed 4000 characters")
        String message
) {
    public AgentChatRequest(String message) {
        this(null, message);
    }
}
