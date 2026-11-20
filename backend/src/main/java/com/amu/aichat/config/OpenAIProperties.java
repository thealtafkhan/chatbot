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

    private String provider = "gemini"; // "gemini" or "openai"
    private String key;
    private String model = "gemini-3.5-flash-lite";
    private String url = "https://generativelanguage.googleapis.com/v1beta/models";

    @PostConstruct
    public void init() {
        // 1. Check system environment variables for GEMINI_API_KEY or GOOGLE_API_KEY
        String envGemini = System.getenv("GEMINI_API_KEY");
        if (envGemini == null || envGemini.trim().isEmpty()) {
            envGemini = System.getenv("GOOGLE_API_KEY");
        }
        if (envGemini != null && !envGemini.trim().isEmpty()) {
            this.key = envGemini.trim();
            this.provider = "gemini";
            this.model = "gemini-3.5-flash-lite";
            this.url = "https://generativelanguage.googleapis.com/v1beta/models";
            log.info("Initialized GEMINI_API_KEY from environment");
        }

        // 2. Check OpenAI key fallback from environment
        if (key == null || key.trim().isEmpty()) {
            String envOpenai = System.getenv("OPENAI_API_KEY");
            if (envOpenai != null && !envOpenai.trim().isEmpty()) {
                this.key = envOpenai.trim();
                this.provider = "openai";
                this.model = "gpt-4o-mini";
                this.url = "https://api.openai.com/v1/chat/completions";
                log.info("Initialized OPENAI_API_KEY from environment");
            }
        }

        // 3. Fallback: Check .env file
        if (key == null || key.trim().isEmpty()) {
            loadFromDotEnv();
        }

        // 4. Auto-detect provider from key format
        autoDetectProvider();

        if (hasValidKey()) {
            log.info("AI Provider [{}] configured successfully (Model: {}, Masked Key: {})",
                    provider, model, getMaskedKey());
        } else {
            log.warn("Gemini / OpenAI API key is NOT configured. Provide GEMINI_API_KEY environment variable or configure via UI/properties.");
        }
    }

    private void autoDetectProvider() {
        if (key == null || key.trim().isEmpty()) return;
        String trimmed = key.trim();
        if (trimmed.startsWith("AIzaSy")) {
            this.provider = "gemini";
            if (this.model.startsWith("gpt-") || this.model.contains("1.5") || this.model.contains("2.0") || this.model.contains("2.5")) {
                this.model = "gemini-3.5-flash-lite";
            }
            if (!this.url.contains("googleapis.com")) {
                this.url = "https://generativelanguage.googleapis.com/v1beta/models";
            }
        } else if (trimmed.startsWith("sk-")) {
            this.provider = "openai";
            if (this.model.startsWith("gemini-")) {
                this.model = "gpt-4o-mini";
            }
            if (this.url.contains("googleapis.com")) {
                this.url = "https://api.openai.com/v1/chat/completions";
            }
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

                    String geminiKey = props.getProperty("GEMINI_API_KEY");
                    if (geminiKey == null || geminiKey.trim().isEmpty()) {
                        geminiKey = props.getProperty("GOOGLE_API_KEY");
                    }
                    if (geminiKey != null && !geminiKey.trim().isEmpty()) {
                        this.key = geminiKey.trim();
                        this.provider = "gemini";
                        String m = props.getProperty("GEMINI_API_MODEL", "gemini-3.5-flash-lite");
                        if (m.contains("1.5") || m.contains("2.0") || m.contains("2.5") || m.startsWith("gpt-")) {
                            m = "gemini-3.5-flash-lite";
                        }
                        this.model = m;
                        this.url = "https://generativelanguage.googleapis.com/v1beta/models";
                        log.info("Loaded GEMINI_API_KEY from {}", envFile.getAbsolutePath());
                        return;
                    }

                    String openaiKey = props.getProperty("OPENAI_API_KEY");
                    if (openaiKey != null && !openaiKey.trim().isEmpty()) {
                        this.key = openaiKey.trim();
                        this.provider = "openai";
                        this.model = props.getProperty("OPENAI_API_MODEL", "gpt-4o-mini");
                        this.url = props.getProperty("OPENAI_API_URL", "https://api.openai.com/v1/chat/completions");
                        log.info("Loaded OPENAI_API_KEY from {}", envFile.getAbsolutePath());
                        return;
                    }
                } catch (Exception e) {
                    log.warn("Could not read {}: {}", path, e.getMessage());
                }
            }
        }
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
        autoDetectProvider();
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
        return key != null && !key.trim().isEmpty() && !key.trim().equals("YOUR_API_KEY");
    }

    public String getMaskedKey() {
        if (!hasValidKey()) return "";
        String trimmed = key.trim();
        if (trimmed.length() <= 8) return "****";
        return trimmed.substring(0, 4) + "..." + trimmed.substring(trimmed.length() - 4);
    }
}
