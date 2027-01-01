
package com.rahim.agentgpt.llm.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rahim.agentgpt.llm.exception.LlmServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GroqService implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(GroqService.class);

    private final RestClient restClient;
    private final String model;
    private final double temperature;
    private final int maxTokens;

    public GroqService(
            RestClient groqRestClient,
            @Value("${groq.api.model}") String model,
            @Value("${groq.api.temperature:0.2}") double temperature,
            @Value("${groq.api.max-tokens:1024}") int maxTokens
    ) {
        this.restClient = groqRestClient;
        this.model = model;
        this.temperature = temperature;
        this.maxTokens = maxTokens;
    }

    @Override
    public String generateResponse(String prompt) {

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", prompt
                        )
                )
        );

        JsonNode response = restClient.post()
                .uri("/chat/completions")
                .body(requestBody)
                .retrieve()
                .body(JsonNode.class);

        if (response == null
                || !response.has("choices")
                || response.get("choices").isEmpty()) {
            throw new IllegalStateException(
                    "Groq returned an empty response"
            );
        }

        return response
                .get("choices")
                .get(0)
                .get("message")
                .get("content")
                .asText();
    }

    /**
     * Calls Groq's OpenAI-compatible Chat Completions endpoint with optional tool definitions.
     */
    public JsonNode createChatCompletion(
            List<Map<String, Object>> messages,
            List<Map<String, Object>> tools
    ) {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("messages", messages);
        requestBody.put("temperature", temperature);
        requestBody.put("max_tokens", maxTokens);

        if (tools != null && !tools.isEmpty()) {
            requestBody.put("tools", tools);
            requestBody.put("tool_choice", "auto");
        }

        try {
            JsonNode response = restClient.post()
                    .uri("/chat/completions")
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null
                    || !response.has("choices")
                    || response.get("choices").isEmpty()) {
                throw new LlmServiceException("Groq returned an empty response");
            }

            return response;
        } catch (RestClientResponseException ex) {
            log.error("Groq API returned HTTP status {}", ex.getStatusCode().value());
            throw new LlmServiceException(
                    "LLM provider returned an error (status " + ex.getStatusCode().value() + ")",
                    ex
            );
        } catch (RestClientException ex) {
            log.error("Failed to communicate with Groq API", ex);
            throw new LlmServiceException("Failed to communicate with LLM provider", ex);
        }
    }
}
