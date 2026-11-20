package com.amu.aichat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "openai.api")
public class OpenAIProperties {

    private String key;
    private String model = "gpt-4o-mini";
    private String url = "https://api.openai.com/v1/chat/completions";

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
}
