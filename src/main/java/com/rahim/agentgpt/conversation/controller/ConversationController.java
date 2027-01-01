package com.rahim.agentgpt.conversation.controller;

import com.rahim.agentgpt.common.response.ApiResponse;
import com.rahim.agentgpt.conversation.dto.ConversationDetailResponse;
import com.rahim.agentgpt.conversation.dto.ConversationSummaryResponse;
import com.rahim.agentgpt.conversation.service.ConversationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ConversationSummaryResponse>>> listConversations(
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Conversations retrieved", conversationService.listConversations(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ConversationDetailResponse>> getConversation(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Conversation retrieved", conversationService.getConversation(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(@PathVariable Long id) {
        conversationService.deleteConversation(id);
        return ResponseEntity.ok(ApiResponse.ok("Conversation deleted", null));
    }
}
