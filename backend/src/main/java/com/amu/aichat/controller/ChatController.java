package com.amu.aichat.controller;

import com.amu.aichat.dto.ChatRequest;
import com.amu.aichat.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/conversations")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * POST /api/conversations/{id}/messages/stream
     * Streams the AI response chunk-by-chunk using Server-Sent Events (SSE).
     */
    @PostMapping(value = "/{id}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamMessage(@PathVariable String id, @Valid @RequestBody ChatRequest request) {
        return chatService.streamMessage(id, request);
    }

    /**
     * POST /api/conversations/{id}/messages/regenerate
     * Regenerates the latest assistant response, replacing it and streaming the new output.
     */
    @PostMapping(value = "/{id}/messages/regenerate", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter regenerateResponse(@PathVariable String id) {
        return chatService.regenerateResponse(id);
    }
}
