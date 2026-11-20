package com.amu.aichat.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.io.File;
import java.io.FileInputStream;
import java.util.Properties;

@Configuration
@ConfigurationProperties(prefix = "openai.api")
public class OpenAIProperties {

    private static final Logger log = LoggerFactory.getLogger(OpenAIProperties.class);

    private String key;
    private String model = "gpt-4o-mini";
    private String url = "https://api.openai.com/v1/chat/completions";

    @PostConstruct
    public void init() {
        // Fallback: Check .env file in root or backend directory if not provided via environment or properties
        if (key == null || key.trim().isEmpty()) {
            loadFromDotEnv();
        }
        if (hasValidKey()) {
            log.info("OpenAI API key configured successfully (Masked: {})", getMaskedKey());
        } else {
            log.warn("OpenAI API key is NOT configured. Provide OPENAI_API_KEY environment variable or configure via UI/properties.");
        }
    }

    private void loadFromDotEnv() {
        String[] possiblePaths = {".env", "backend/.env", "../.env"};
        for (String path : possiblePaths) {
            File envFile = new File(path);
            if (envFile.exists() && envFile.isFile()) {
                try (FileInputStream fis = new FileInputStream(envFile)) {
                    Properties props = new Properties();
                    props.load(fis);
                    String envKey = props.getProperty("OPENAI_API_KEY");
                    if (envKey != null && !envKey.trim().isEmpty()) {
                        this.key = envKey.trim();
                        log.info("Loaded OPENAI_API_KEY from {}", envFile.getAbsolutePath());
                    }
                    String envModel = props.getProperty("OPENAI_API_MODEL");
                    if (envModel != null && !envModel.trim().isEmpty()) {
                        this.model = envModel.trim();
                    }
                    String envUrl = props.getProperty("OPENAI_API_URL");
                    if (envUrl != null && !envUrl.trim().isEmpty()) {
                        this.url = envUrl.trim();
                    }
                    return;
                } catch (Exception e) {
                    log.warn("Could not read {}: {}", path, e.getMessage());
                }
            }
        }
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public boolean hasValidKey() {
        return key != null && !key.trim().isEmpty() && !key.trim().equals("YOUR_OPENAI_API_KEY");
    }

    public String getMaskedKey() {
        if (!hasValidKey()) return "";
        String trimmed = key.trim();
        if (trimmed.length() <= 8) return "sk-...****";
        return trimmed.substring(0, 3) + "..." + trimmed.substring(trimmed.length() - 4);
    }
}
