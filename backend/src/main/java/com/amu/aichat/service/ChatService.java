package com.amu.aichat.service;

import com.amu.aichat.dto.ChatMessageResponse;
import com.amu.aichat.dto.ChatRequest;
import com.amu.aichat.exception.ResourceNotFoundException;
import com.amu.aichat.model.ChatMessage;
import com.amu.aichat.model.Conversation;
import com.amu.aichat.model.Tone;
import com.amu.aichat.repository.ChatMessageRepository;
import com.amu.aichat.repository.ConversationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final long SSE_TIMEOUT = 180_000L; // 3 minutes

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ConversationService conversationService;
    private final OpenAIService openAIService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    // Prevent duplicate concurrent requests per conversation
    private final Set<String> activeConversations = ConcurrentHashMap.newKeySet();

    public ChatService(ConversationRepository conversationRepository,
                       ChatMessageRepository chatMessageRepository,
                       ConversationService conversationService,
                       OpenAIService openAIService,
                       ObjectMapper objectMapper,
                       TransactionTemplate transactionTemplate) {
        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.conversationService = conversationService;
        this.openAIService = openAIService;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Submits a user prompt, streams the AI response chunk-by-chunk via SSE,
     * and persists the complete result in the database upon finish.
     */
    public SseEmitter streamMessage(String conversationId, ChatRequest request) {
        if (!activeConversations.add(conversationId)) {
            throw new IllegalStateException("A response is already being generated for this conversation. Please wait.");
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        emitter.onCompletion(() -> activeConversations.remove(conversationId));
        emitter.onTimeout(() -> {
            activeConversations.remove(conversationId);
            emitter.complete();
        });
        emitter.onError(e -> {
            activeConversations.remove(conversationId);
            emitter.complete();
        });

        executorService.submit(() -> {
            try {
                // 1. Load and update conversation with User message in a transaction
                final Tone tone = Tone.fromString(request.getTone());
                final List<ChatMessage> historySnapshot = new ArrayList<>();

                transactionTemplate.executeWithoutResult(status -> {
                    Conversation conversation = conversationRepository.findById(conversationId)
                            .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with ID: " + conversationId));

                    // Title generation on first user prompt
                    if (conversation.getMessages().isEmpty() || "New Chat".equals(conversation.getTitle())) {
                        conversation.setTitle(conversationService.generateTitle(request.getPrompt()));
                    }

                    // Append user message
                    ChatMessage userMessage = new ChatMessage(conversation, "user", request.getPrompt(), null);
                    conversation.addMessage(userMessage);
                    conversationRepository.save(conversation);

                    // Copy history for LLM context
                    historySnapshot.addAll(conversation.getMessages());
                });

                // 2. Stream AI completion from OpenAI
                String fullResponse = openAIService.streamChatCompletion(
                        historySnapshot,
                        request.getPrompt(),
                        tone,
                        chunk -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("chunk")
                                        .data(chunk));
                            } catch (IOException e) {
                                log.warn("Client disconnected during SSE stream: {}", e.getMessage());
                                throw new RuntimeException("Client disconnected", e);
                            }
                        }
                );

                // 3. Save completed assistant message in database
                final ChatMessage[] savedAssistantMsg = new ChatMessage[1];
                transactionTemplate.executeWithoutResult(status -> {
                    Conversation conversation = conversationRepository.findById(conversationId)
                            .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with ID: " + conversationId));

                    ChatMessage assistantMessage = new ChatMessage(conversation, "assistant", fullResponse, tone);
                    conversation.addMessage(assistantMessage);
                    conversationRepository.save(conversation);
                    savedAssistantMsg[0] = assistantMessage;
                });

                // 4. Send completion event to frontend
                ChatMessageResponse responseDto = ChatMessageResponse.fromEntity(savedAssistantMsg[0]);
                emitter.send(SseEmitter.event()
                        .name("complete")
                        .data(objectMapper.writeValueAsString(responseDto)));

                emitter.complete();

            } catch (Exception ex) {
                log.error("Error during message streaming for conversation {}", conversationId, ex);
                try {
                    Map<String, String> errPayload = new HashMap<>();
                    errPayload.put("error", ex.getMessage());
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data(objectMapper.writeValueAsString(errPayload)));
                } catch (Exception sendErr) {
                    log.debug("Could not send SSE error payload", sendErr);
                } finally {
                    emitter.complete();
                }
            } finally {
                activeConversations.remove(conversationId);
            }
        });

        return emitter;
    }

    /**
     * Regenerates the latest assistant response by reusing the preceding user prompt and tone,
     * replacing the prior assistant response in the database.
     */
    public SseEmitter regenerateResponse(String conversationId) {
        if (!activeConversations.add(conversationId)) {
            throw new IllegalStateException("A response is already being generated for this conversation. Please wait.");
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        emitter.onCompletion(() -> activeConversations.remove(conversationId));
        emitter.onTimeout(() -> {
            activeConversations.remove(conversationId);
            emitter.complete();
        });
        emitter.onError(e -> {
            activeConversations.remove(conversationId);
            emitter.complete();
        });

        executorService.submit(() -> {
            try {
                final List<ChatMessage> historyForPrompt = new ArrayList<>();
                final String[] promptHolder = new String[1];
                final Tone[] toneHolder = new Tone[1];

                // 1. Transaction to find previous prompt and remove previous assistant message
                transactionTemplate.executeWithoutResult(status -> {
                    Conversation conversation = conversationRepository.findById(conversationId)
                            .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with ID: " + conversationId));

                    List<ChatMessage> msgs = conversation.getMessages();
                    if (msgs.isEmpty()) {
                        throw new IllegalStateException("Cannot regenerate. Conversation has no messages.");
                    }

                    ChatMessage lastMsg = msgs.get(msgs.size() - 1);
                    Tone targetTone = Tone.PROFESSIONAL;

                    if ("assistant".equalsIgnoreCase(lastMsg.getRole())) {
                        if (lastMsg.getTone() != null) {
                            targetTone = lastMsg.getTone();
                        }
                        // Remove last assistant message
                        conversation.removeLastMessage();
                        chatMessageRepository.delete(lastMsg);
                    }

                    if (conversation.getMessages().isEmpty()) {
                        throw new IllegalStateException("No user message found to regenerate from.");
                    }

                    // The last message is now the user message
                    ChatMessage userPromptMsg = conversation.getMessages().get(conversation.getMessages().size() - 1);
                    promptHolder[0] = userPromptMsg.getContent();
                    toneHolder[0] = targetTone;

                    conversationRepository.save(conversation);
                    historyForPrompt.addAll(conversation.getMessages());
                });

                // 2. Stream newly generated response
                String fullResponse = openAIService.streamChatCompletion(
                        historyForPrompt,
                        promptHolder[0],
                        toneHolder[0],
                        chunk -> {
                            try {
                                emitter.send(SseEmitter.event()
                                        .name("chunk")
                                        .data(chunk));
                            } catch (IOException e) {
                                log.warn("Client disconnected during regenerate stream: {}", e.getMessage());
                                throw new RuntimeException("Client disconnected", e);
                            }
                        }
                );

                // 3. Persist new assistant response in DB
                final ChatMessage[] savedAssistantMsg = new ChatMessage[1];
                transactionTemplate.executeWithoutResult(status -> {
                    Conversation conversation = conversationRepository.findById(conversationId)
                            .orElseThrow(() -> new ResourceNotFoundException("Conversation not found with ID: " + conversationId));

                    ChatMessage newAssistantMessage = new ChatMessage(conversation, "assistant", fullResponse, toneHolder[0]);
                    conversation.addMessage(newAssistantMessage);
                    conversationRepository.save(conversation);
                    savedAssistantMsg[0] = newAssistantMessage;
                });

                // 4. Send completion event
                ChatMessageResponse responseDto = ChatMessageResponse.fromEntity(savedAssistantMsg[0]);
                emitter.send(SseEmitter.event()
                        .name("complete")
                        .data(objectMapper.writeValueAsString(responseDto)));

                emitter.complete();

            } catch (Exception ex) {
                log.error("Error during response regeneration for conversation {}", conversationId, ex);
                try {
                    Map<String, String> errPayload = new HashMap<>();
                    errPayload.put("error", ex.getMessage());
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data(objectMapper.writeValueAsString(errPayload)));
                } catch (Exception sendErr) {
                    log.debug("Could not send SSE error payload", sendErr);
                } finally {
                    emitter.complete();
                }
            } finally {
                activeConversations.remove(conversationId);
            }
        });

        return emitter;
    }
}
