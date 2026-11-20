package com.amu.aichat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChatRequest {

    @NotBlank(message = "Prompt cannot be empty")
    @Size(max = 10000, message = "Prompt exceeds maximum allowed length of 10,000 characters")
    private String prompt;

    private String tone; // PROFESSIONAL, CASUAL, CONCISE

    public ChatRequest() {
    }

    public ChatRequest(String prompt, String tone) {
        this.prompt = prompt;
        this.tone = tone;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }
}
