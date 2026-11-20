package com.amu.aichat.model;

public enum Tone {
    PROFESSIONAL("You are a helpful, professional AI assistant. Adopt a formal tone with well-structured, clear, and articulate responses. Focus on high-quality professional communication."),
    CASUAL("You are a friendly, warm, and approachable AI companion. Adopt a relaxed, conversational tone with natural language, approachable explanations, and an engaging personality."),
    CONCISE("You are a concise and efficient AI assistant. Provide short, direct, and actionable answers without unnecessary fluff, pleasantries, or verbose background information.");

    private final String systemPromptModifier;

    Tone(String systemPromptModifier) {
        this.systemPromptModifier = systemPromptModifier;
    }

    public String getSystemPromptModifier() {
        return systemPromptModifier;
    }

    public static Tone fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return PROFESSIONAL;
        }
        try {
            return Tone.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return PROFESSIONAL;
        }
    }
}
