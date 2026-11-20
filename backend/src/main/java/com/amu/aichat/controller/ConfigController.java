package com.amu.aichat.controller;

import com.amu.aichat.config.OpenAIProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/config")
public class ConfigController {

    private final OpenAIProperties openAIProperties;

    public ConfigController(OpenAIProperties openAIProperties) {
        this.openAIProperties = openAIProperties;
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getConfigStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("configured", openAIProperties.hasValidKey());
        status.put("provider", openAIProperties.getProvider());
        status.put("maskedKey", openAIProperties.getMaskedKey());
        status.put("model", openAIProperties.getModel());
        status.put("url", openAIProperties.getUrl());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/api-key")
    public ResponseEntity<Map<String, Object>> updateApiKey(@RequestBody Map<String, String> request) {
        String newKey = request.get("apiKey");
        if (newKey == null || newKey.trim().isEmpty()) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "API key cannot be empty");
            return ResponseEntity.badRequest().body(err);
        }

        String provider = request.getOrDefault("provider", "gemini");
        openAIProperties.setProvider(provider);
        openAIProperties.setKey(newKey.trim());

        String newModel = request.get("model");
        if (newModel != null && !newModel.trim().isEmpty()) {
            openAIProperties.setModel(newModel.trim());
        } else {
            openAIProperties.setModel("gemini".equalsIgnoreCase(provider) ? "gemini-1.5-flash" : "gpt-4o-mini");
        }

        String newUrl = request.get("url");
        if (newUrl != null && !newUrl.trim().isEmpty()) {
            openAIProperties.setUrl(newUrl.trim());
        }

        // Persist to .env safely (ignored in .gitignore)
        try {
            File envFile = new File(".env");
            StringBuilder sb = new StringBuilder();
            if ("gemini".equalsIgnoreCase(openAIProperties.getProvider())) {
                sb.append("GEMINI_API_KEY=").append(newKey.trim()).append("\n");
                sb.append("GEMINI_API_MODEL=").append(openAIProperties.getModel()).append("\n");
                sb.append("AI_PROVIDER=gemini\n");
            } else {
                sb.append("OPENAI_API_KEY=").append(newKey.trim()).append("\n");
                sb.append("OPENAI_API_MODEL=").append(openAIProperties.getModel()).append("\n");
                sb.append("OPENAI_API_URL=").append(openAIProperties.getUrl()).append("\n");
                sb.append("AI_PROVIDER=openai\n");
            }
            try (FileOutputStream fos = new FileOutputStream(envFile)) {
                fos.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            // In-memory update still active
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("message", "API key configured successfully for " + openAIProperties.getProvider());
        resp.put("provider", openAIProperties.getProvider());
        resp.put("maskedKey", openAIProperties.getMaskedKey());
        resp.put("model", openAIProperties.getModel());
        return ResponseEntity.ok(resp);
    }
}
