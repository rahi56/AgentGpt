package com.rahim.agentgpt.agent.controller;

import com.rahim.agentgpt.agent.dto.AgentChatRequest;
import com.rahim.agentgpt.agent.dto.AgentChatResponse;
import com.rahim.agentgpt.agent.service.AgentOrchestrator;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentOrchestrator agentOrchestrator;

    public AgentController(AgentOrchestrator agentOrchestrator) {
        this.agentOrchestrator = agentOrchestrator;
    }

    @PostMapping("/chat")
    public ResponseEntity<AgentChatResponse> chat(@Valid @RequestBody AgentChatRequest request) {
        AgentChatResponse response = agentOrchestrator.chat(request.conversationId(), request.message());
        return ResponseEntity.ok(response);
    }
}
