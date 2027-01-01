package com.rahim.agentgpt.conversation.dto;

import com.rahim.agentgpt.conversation.entity.Conversation;
import java.time.LocalDateTime;
import java.util.List;

public record ConversationDetailResponse(
        Long id,
        String title,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<ChatMessageResponse> messages
) {
    public static ConversationDetailResponse from(Conversation conversation, List<ChatMessageResponse> messages) {
        return new ConversationDetailResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                messages
        );
    }
}
