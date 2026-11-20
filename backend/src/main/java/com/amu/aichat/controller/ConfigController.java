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

        openAIProperties.setKey(newKey.trim());

        String newModel = request.get("model");
        if (newModel != null && !newModel.trim().isEmpty()) {
            openAIProperties.setModel(newModel.trim());
        }

        String newUrl = request.get("url");
        if (newUrl != null && !newUrl.trim().isEmpty()) {
            openAIProperties.setUrl(newUrl.trim());
        }

        // Persist to .env safely (ignored in .gitignore)
        try {
            File envFile = new File(".env");
            String content = "OPENAI_API_KEY=" + newKey.trim() + "\n"
                    + "OPENAI_API_MODEL=" + openAIProperties.getModel() + "\n"
                    + "OPENAI_API_URL=" + openAIProperties.getUrl() + "\n";
            try (FileOutputStream fos = new FileOutputStream(envFile)) {
                fos.write(content.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            // Memory update still successful even if disk write fails
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("message", "API key configured successfully");
        resp.put("maskedKey", openAIProperties.getMaskedKey());
        resp.put("model", openAIProperties.getModel());
        return ResponseEntity.ok(resp);
    }
}
