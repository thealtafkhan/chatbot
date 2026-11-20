package com.amu.aichat.dto;

import com.amu.aichat.model.ChatMessage;
import java.time.Instant;

public class ChatMessageResponse {

    private String id;
    private String role;
    private String content;
    private Instant timestamp;
    private String tone;

    public ChatMessageResponse() {
    }

    public ChatMessageResponse(String id, String role, String content, Instant timestamp, String tone) {
        this.id = id;
        this.role = role;
        this.content = content;
        this.timestamp = timestamp;
        this.tone = tone;
    }

    public static ChatMessageResponse fromEntity(ChatMessage message) {
        if (message == null) return null;
        return new ChatMessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getTimestamp(),
                message.getTone() != null ? message.getTone().name() : null
        );
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getTone() {
        return tone;
    }

    public void setTone(String tone) {
        this.tone = tone;
    }
}
