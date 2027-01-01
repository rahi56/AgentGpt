package com.rahim.agentgpt.llm.dto;

public class ChatResponse {

    private String provider;
    private String model;
    private String response;

    public ChatResponse() {
    }

    public ChatResponse(String provider, String model, String response) {
        this.provider = provider;
        this.model = model;
        this.response = response;
    }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }

    public String getResponse() {
        return response;
    }
}