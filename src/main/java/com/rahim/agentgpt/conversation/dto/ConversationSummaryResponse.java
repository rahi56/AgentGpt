package com.rahim.agentgpt.conversation.dto;

import com.rahim.agentgpt.conversation.entity.Conversation;
import java.time.LocalDateTime;

public record ConversationSummaryResponse(
        Long id,
        String title,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ConversationSummaryResponse from(Conversation conversation) {
        return new ConversationSummaryResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }
}
