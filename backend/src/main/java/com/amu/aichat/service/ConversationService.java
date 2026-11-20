package com.amu.aichat.service;

import com.amu.aichat.dto.ConversationResponse;
import com.amu.aichat.exception.ResourceNotFoundException;
import com.amu.aichat.model.Conversation;
import com.amu.aichat.repository.ConversationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;

    public ConversationService(ConversationRepository conversationRepository) {
        this.conversationRepository = conversationRepository;
    }

    @Transactional
    public ConversationResponse createConversation() {
        Conversation conversation = new Conversation("New Chat");
        Conversation saved = conversationRepository.save(conversation);
        return ConversationResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> getAllConversations() {
        return conversationRepository.findAllOrderByUpdatedAtDesc()
                .stream()
                .map(ConversationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Conversation getConversationEntity(String id) {
        return conversationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public ConversationResponse getConversationById(String id) {
        Conversation conversation = getConversationEntity(id);
        return ConversationResponse.fromEntity(conversation);
    }

    @Transactional
    public void deleteConversation(String id) {
        if (!conversationRepository.existsById(id)) {
            throw new ResourceNotFoundException("Cannot delete. Conversation not found with ID: " + id);
        }
        conversationRepository.deleteById(id);
    }

    @Transactional
    public Conversation save(Conversation conversation) {
        conversation.setUpdatedAt(Instant.now());
        return conversationRepository.save(conversation);
    }

    /**
     * Automatically derives a clean, readable conversation title based on the first prompt.
     */
    public String generateTitle(String firstPrompt) {
        if (firstPrompt == null || firstPrompt.trim().isEmpty()) {
            return "New Chat";
        }
        String clean = firstPrompt.trim().replaceAll("\\s+", " ");
        if (clean.length() > 40) {
            clean = clean.substring(0, 37) + "...";
        }
        // Capitalize first letter
        return Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
    }
}
