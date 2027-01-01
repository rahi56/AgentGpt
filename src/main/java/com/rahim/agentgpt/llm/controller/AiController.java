
package com.rahim.agentgpt.llm.controller;

import com.rahim.agentgpt.llm.dto.ChatRequest;
import com.rahim.agentgpt.llm.dto.ChatResponse;
import com.rahim.agentgpt.llm.service.GroqService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final GroqService groqService;
    private final String model;

    public AiController(
            GroqService groqService,
            @Value("${groq.api.model}") String model
    ) {
        this.groqService = groqService;
        this.model = model;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(
            @Valid @RequestBody ChatRequest request
    ) {
        String response = groqService.generateResponse(
                request.getPrompt()
        );

        ChatResponse chatResponse = new ChatResponse(
                "Groq",
                model,
                response
        );

        return ResponseEntity.ok(chatResponse);
    }
}
