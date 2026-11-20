package com.amu.aichat.service;

import com.amu.aichat.config.OpenAIProperties;
import com.amu.aichat.exception.OpenAIConfigurationException;
import com.amu.aichat.model.ChatMessage;
import com.amu.aichat.model.Tone;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;

@Service
public class OpenAIService {

    private static final Logger log = LoggerFactory.getLogger(OpenAIService.class);

    private final OpenAIProperties openAIProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAIService(OpenAIProperties openAIProperties, ObjectMapper objectMapper) {
        this.openAIProperties = openAIProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    /**
     * Streams responses from OpenAI chat completion endpoint.
     *
     * @param history Prior conversation messages for context
     * @param currentPrompt The current user prompt
     * @param tone The selected tone
     * @param chunkConsumer Consumer for streaming text chunks to caller
     * @return The complete aggregated response string
     */
    public String streamChatCompletion(List<ChatMessage> history, String currentPrompt, Tone tone, Consumer<String> chunkConsumer) {
        if (!openAIProperties.hasValidKey()) {
            throw new OpenAIConfigurationException(
                    "OpenAI API key is missing or not configured. Please set the OPENAI_API_KEY environment variable or define 'openai.api.key' in backend application.properties."
            );
        }

        try {
            List<Map<String, String>> messages = new ArrayList<>();

            // 1. System Prompt with Tone instruction
            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", tone.getSystemPromptModifier());
            messages.add(systemMessage);

            // 2. Conversation context history (up to last 10 messages for context)
            if (history != null && !history.isEmpty()) {
                int startIdx = Math.max(0, history.size() - 10);
                for (int i = startIdx; i < history.size(); i++) {
                    ChatMessage msg = history.get(i);
                    Map<String, String> histMsg = new HashMap<>();
                    histMsg.put("role", msg.getRole());
                    histMsg.put("content", msg.getContent());
                    messages.add(histMsg);
                }
            }

            // 3. Current User Message (if not already the last history item)
            if (currentPrompt != null && !currentPrompt.trim().isEmpty()) {
                boolean alreadyInHistory = history != null && !history.isEmpty()
                        && history.get(history.size() - 1).getContent().equals(currentPrompt);
                if (!alreadyInHistory) {
                    Map<String, String> userMsg = new HashMap<>();
                    userMsg.put("role", "user");
                    userMsg.put("content", currentPrompt);
                    messages.add(userMsg);
                }
            }

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", openAIProperties.getModel());
            requestBody.put("messages", messages);
            requestBody.put("stream", true);

            String requestJson = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(openAIProperties.getUrl()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + openAIProperties.getKey().trim())
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                    .timeout(Duration.ofSeconds(60))
                    .build();

            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

            int statusCode = response.statusCode();
            if (statusCode != 200) {
                try (BufferedReader errorReader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                    StringBuilder errorBody = new StringBuilder();
                    String line;
                    while ((line = errorReader.readLine()) != null) {
                        errorBody.append(line);
                    }
                    log.error("OpenAI API returned HTTP {}: {}", statusCode, errorBody);
                    throw new RuntimeException("OpenAI API Error (HTTP " + statusCode + "): " + errorBody);
                }
            }

            StringBuilder fullResponse = new StringBuilder();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith(":")) {
                        continue;
                    }
                    if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();
                        if ("[DONE]".equals(data)) {
                            break;
                        }

                        try {
                            JsonNode rootNode = objectMapper.readTree(data);
                            JsonNode choices = rootNode.path("choices");
                            if (choices.isArray() && !choices.isEmpty()) {
                                JsonNode delta = choices.get(0).path("delta");
                                if (delta.has("content")) {
                                    String chunk = delta.get("content").asText("");
                                    if (!chunk.isEmpty()) {
                                        fullResponse.append(chunk);
                                        chunkConsumer.accept(chunk);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("Failed to parse OpenAI stream chunk: {}", data, e);
                        }
                    }
                }
            }

            return fullResponse.toString();

        } catch (OpenAIConfigurationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Exception during OpenAI streaming", e);
            throw new RuntimeException("Error communicating with OpenAI: " + e.getMessage(), e);
        }
    }
}
