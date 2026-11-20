package com.amu.aichat.controller;

import com.amu.aichat.dto.ConversationResponse;
import com.amu.aichat.service.ConversationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    /**
     * POST /api/conversations - Create a new conversation.
     */
    @PostMapping
    public ResponseEntity<ConversationResponse> createConversation() {
        ConversationResponse response = conversationService.createConversation();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/conversations - Retrieve all conversations for the history sidebar.
     */
    @GetMapping
    public ResponseEntity<List<ConversationResponse>> getAllConversations() {
        List<ConversationResponse> conversations = conversationService.getAllConversations();
        return ResponseEntity.ok(conversations);
    }

    /**
     * GET /api/conversations/{id} - Retrieve a conversation with all messages.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ConversationResponse> getConversationById(@PathVariable String id) {
        ConversationResponse conversation = conversationService.getConversationById(id);
        return ResponseEntity.ok(conversation);
    }

    /**
     * DELETE /api/conversations/{id} - Delete a conversation.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable String id) {
        conversationService.deleteConversation(id);
        return ResponseEntity.noContent().build();
    }
}
