package com.rahim.agentgpt.conversation.service;

import com.rahim.agentgpt.common.exception.ResourceNotFoundException;
import com.rahim.agentgpt.common.security.CurrentUserProvider;
import com.rahim.agentgpt.conversation.dto.ChatMessageResponse;
import com.rahim.agentgpt.conversation.dto.ConversationDetailResponse;
import com.rahim.agentgpt.conversation.dto.ConversationSummaryResponse;
import com.rahim.agentgpt.conversation.entity.ChatMessage;
import com.rahim.agentgpt.conversation.entity.Conversation;
import com.rahim.agentgpt.conversation.entity.MessageRole;
import com.rahim.agentgpt.conversation.repository.ChatMessageRepository;
import com.rahim.agentgpt.conversation.repository.ConversationRepository;
import com.rahim.agentgpt.user.entity.User;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final CurrentUserProvider currentUserProvider;
    private final int contextWindowSize;

    public ConversationService(
            ConversationRepository conversationRepository,
            ChatMessageRepository chatMessageRepository,
            CurrentUserProvider currentUserProvider,
            @Value("${agent.context-window-messages:20}") int contextWindowSize
    ) {
        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.currentUserProvider = currentUserProvider;
        this.contextWindowSize = Math.max(4, contextWindowSize);
    }

    @Transactional
    public Conversation getOrCreateConversation(Long conversationId, String initialUserMessage) {
        Long userId = currentUserProvider.getCurrentUserId();
        if (conversationId != null) {
            return conversationRepository.findByIdAndUserId(conversationId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with id: " + conversationId));
        }
        User user = currentUserProvider.getCurrentUser();
        String title = buildTitle(initialUserMessage);
        return conversationRepository.save(new Conversation(user, title));
    }

    @Transactional
    public ChatMessage saveMessage(
            Conversation conversation,
            MessageRole role,
            String content,
            String toolCallId,
            String toolName,
            String toolCallsJson
    ) {
        conversation.touch();
        conversationRepository.save(conversation);
        return chatMessageRepository.save(
                new ChatMessage(conversation, role, content, toolCallId, toolName, toolCallsJson)
        );
    }

    /**
     * Loads the recent context window of messages in chronological order, dropping orphaned leading TOOL messages
     * so OpenAI/Groq tool_call -> tool message invariants remain valid.
     */
    @Transactional(readOnly = true)
    public List<ChatMessage> getRecentContextMessages(Long conversationId) {
        List<ChatMessage> desc = chatMessageRepository.findByConversationIdOrderByCreatedAtDescIdDesc(
                conversationId,
                PageRequest.of(0, contextWindowSize)
        );
        List<ChatMessage> chronological = new ArrayList<>(desc);
        Collections.reverse(chronological);

        int startIndex = 0;
        while (startIndex < chronological.size() && chronological.get(startIndex).getRole() == MessageRole.TOOL) {
            startIndex++;
        }
        return startIndex == 0 ? chronological : chronological.subList(startIndex, chronological.size());
    }

    @Transactional(readOnly = true)
    public Page<ConversationSummaryResponse> listConversations(Pageable pageable) {
        Long userId = currentUserProvider.getCurrentUserId();
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId, pageable)
                .map(ConversationSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public ConversationDetailResponse getConversation(Long id) {
        Long userId = currentUserProvider.getCurrentUserId();
        Conversation conversation = conversationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with id: " + id));
        List<ChatMessageResponse> messages = chatMessageRepository
                .findByConversationIdOrderByCreatedAtAscIdAsc(id).stream()
                .map(ChatMessageResponse::from)
                .toList();
        return ConversationDetailResponse.from(conversation, messages);
    }

    @Transactional
    public void deleteConversation(Long id) {
        Long userId = currentUserProvider.getCurrentUserId();
        Conversation conversation = conversationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with id: " + id));
        conversationRepository.delete(conversation);
    }

    private String buildTitle(String message) {
        if (message == null || message.isBlank()) {
            return "New Conversation";
        }
        String trimmed = message.trim().replaceAll("\\s+", " ");
        return trimmed.length() <= 60 ? trimmed : trimmed.substring(0, 57) + "...";
    }
}
