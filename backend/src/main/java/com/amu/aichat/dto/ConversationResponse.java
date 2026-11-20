package com.amu.aichat.dto;

import com.amu.aichat.model.Conversation;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ConversationResponse {

    private String id;
    private String title;
    private Instant createdAt;
    private Instant updatedAt;
    private List<ChatMessageResponse> messages = new ArrayList<>();

    public ConversationResponse() {
    }

    public ConversationResponse(String id, String title, Instant createdAt, Instant updatedAt, List<ChatMessageResponse> messages) {
        this.id = id;
        this.title = title;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.messages = messages != null ? messages : new ArrayList<>();
    }

    public static ConversationResponse fromEntity(Conversation conversation) {
        if (conversation == null) return null;
        List<ChatMessageResponse> messageResponses = conversation.getMessages() != null
                ? conversation.getMessages().stream()
                .map(ChatMessageResponse::fromEntity)
                .collect(Collectors.toList())
                : new ArrayList<>();

        return new ConversationResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                messageResponses
        );
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ChatMessageResponse> getMessages() {
        return messages;
    }

    public void setMessages(List<ChatMessageResponse> messages) {
        this.messages = messages;
    }
}
