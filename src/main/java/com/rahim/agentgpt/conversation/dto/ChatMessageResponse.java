package com.rahim.agentgpt.conversation.dto;

import com.rahim.agentgpt.conversation.entity.ChatMessage;
import com.rahim.agentgpt.conversation.entity.MessageRole;
import java.time.LocalDateTime;

public record ChatMessageResponse(
        Long id,
        MessageRole role,
        String content,
        String toolCallId,
        String toolName,
        LocalDateTime createdAt
) {
    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getToolCallId(),
                message.getToolName(),
                message.getCreatedAt()
        );
    }
}
