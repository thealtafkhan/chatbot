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
     * Streams responses from Gemini API or OpenAI API based on configuration.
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
                    "Gemini API key is missing or not configured. Please set the GEMINI_API_KEY environment variable or configure it via the Settings modal in the UI."
            );
        }

        if ("gemini".equalsIgnoreCase(openAIProperties.getProvider()) || openAIProperties.getKey().trim().startsWith("AIzaSy")) {
            return streamGeminiCompletion(history, currentPrompt, tone, chunkConsumer);
        } else {
            return streamOpenAiCompletion(history, currentPrompt, tone, chunkConsumer);
        }
    }

    /**
     * Native Google Gemini API streaming with Server-Sent Events (alt=sse).
     */
    private String streamGeminiCompletion(List<ChatMessage> history, String currentPrompt, Tone tone, Consumer<String> chunkConsumer) {
        try {
            String model = openAIProperties.getModel();
            if (model == null || model.startsWith("gpt-") || model.contains("1.5") || model.contains("2.0") || model.contains("2.5")) {
                model = "gemini-3.5-flash-lite";
            }

            // Gemini streaming URL: https://generativelanguage.googleapis.com/v1beta/models/{model}:streamGenerateContent?alt=sse&key={API_KEY}
            String geminiUrl = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":streamGenerateContent?alt=sse&key=" + openAIProperties.getKey().trim();

            Map<String, Object> requestPayload = new HashMap<>();

            // 1. System Instruction with Tone
            Map<String, Object> systemInstruction = new HashMap<>();
            List<Map<String, String>> sysParts = new ArrayList<>();
            Map<String, String> sysPart = new HashMap<>();
            sysPart.put("text", tone.getSystemPromptModifier());
            sysParts.add(sysPart);
            systemInstruction.put("parts", sysParts);
            requestPayload.put("system_instruction", systemInstruction);

            // 2. Chat Contents (user and model turns)
            List<Map<String, Object>> contents = new ArrayList<>();

            if (history != null && !history.isEmpty()) {
                int startIdx = Math.max(0, history.size() - 10);
                for (int i = startIdx; i < history.size(); i++) {
                    ChatMessage msg = history.get(i);
                    String geminiRole = "assistant".equalsIgnoreCase(msg.getRole()) ? "model" : "user";
                    Map<String, Object> turn = new HashMap<>();
                    turn.put("role", geminiRole);
                    List<Map<String, String>> parts = new ArrayList<>();
                    Map<String, String> p = new HashMap<>();
                    p.put("text", msg.getContent());
                    parts.add(p);
                    turn.put("parts", parts);
                    contents.add(turn);
                }
            }

            // Current prompt turn (if not already appended in history)
            boolean alreadyPresent = false;
            if (!contents.isEmpty()) {
                Map<String, Object> lastTurn = contents.get(contents.size() - 1);
                if ("user".equals(lastTurn.get("role"))) {
                    List<?> parts = (List<?>) lastTurn.get("parts");
                    if (parts != null && !parts.isEmpty()) {
                        Map<?, ?> firstPart = (Map<?, ?>) parts.get(0);
                        if (currentPrompt.equals(firstPart.get("text"))) {
                            alreadyPresent = true;
                        }
                    }
                }
            }

            if (!alreadyPresent) {
                Map<String, Object> userTurn = new HashMap<>();
                userTurn.put("role", "user");
                List<Map<String, String>> parts = new ArrayList<>();
                Map<String, String> p = new HashMap<>();
                p.put("text", currentPrompt);
                parts.add(p);
                userTurn.put("parts", parts);
                contents.add(userTurn);
            }

            requestPayload.put("contents", contents);

            String requestJson = objectMapper.writeValueAsString(requestPayload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(geminiUrl))
                    .header("Content-Type", "application/json")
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
                    log.error("Gemini API error HTTP {}: {}", statusCode, errorBody);
                    throw new RuntimeException("Gemini API Error (HTTP " + statusCode + "): " + errorBody);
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
                        try {
                            JsonNode rootNode = objectMapper.readTree(data);
                            JsonNode candidates = rootNode.path("candidates");
                            if (candidates.isArray() && !candidates.isEmpty()) {
                                JsonNode parts = candidates.get(0).path("content").path("parts");
                                if (parts.isArray()) {
                                    for (JsonNode part : parts) {
                                        if (part.has("text")) {
                                            String chunk = part.get("text").asText("");
                                            if (!chunk.isEmpty()) {
                                                fullResponse.append(chunk);
                                                chunkConsumer.accept(chunk);
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("Failed to parse Gemini chunk: {}", data, e);
                        }
                    }
                }
            }

            return fullResponse.toString();

        } catch (Exception e) {
            log.error("Exception during Gemini streaming", e);
            throw new RuntimeException("Error communicating with Gemini API: " + e.getMessage(), e);
        }
    }

    /**
     * Standard OpenAI streaming implementation.
     */
    private String streamOpenAiCompletion(List<ChatMessage> history, String currentPrompt, Tone tone, Consumer<String> chunkConsumer) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            // 1. System Prompt with Tone instruction
            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", tone.getSystemPromptModifier());
            messages.add(systemMessage);

            // 2. Conversation context history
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

            // 3. Current User Message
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
                            log.warn("Failed to parse stream chunk: {}", data, e);
                        }
                    }
                }
            }

            return fullResponse.toString();

        } catch (Exception e) {
            log.error("Exception during OpenAI streaming", e);
            throw new RuntimeException("Error communicating with AI API: " + e.getMessage(), e);
        }
    }
}
